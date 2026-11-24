#!/usr/bin/env python3
"""
dha_gap.py - Find Kenyan health facilities NOT yet onboarded to a DHA-certified system.

Steps (each is a subcommand):

  1. fetch-kmhfl   Download the master facility list from the KMHFR API to CSV.
  2. extract-pdf   Pull tables out of a PDF (e.g. SHA contracted-facilities list) into CSV.
  3. match         Compare master list vs onboarded list (and optionally SHA list),
                   write an Excel workbook of facilities that are not onboarded.

Install:
  pip install pandas openpyxl rapidfuzz pdfplumber requests

Examples:
  python dha_gap.py fetch-kmhfl --out kmhfl.csv
  python dha_gap.py extract-pdf sha_contracted.pdf --out sha.csv
  python dha_gap.py match --master kmhfl.csv --onboarded dha_onboarded.csv \
      --sha sha.csv --out dha_gap.xlsx

Input files can be CSV or Excel (.xlsx/.xls). Column names are auto-detected
(code / name / county). Override with --master-code-col, --onb-name-col, etc.
"""

import argparse
import re
import sys
import time
from pathlib import Path

import pandas as pd

# --------------------------------------------------------------------------
# Column auto-detection
# --------------------------------------------------------------------------

CODE_HINTS = ["code", "mfl_code", "mflcode", "mfl code", "kmhfl code", "kmhfl_code",
              "facility code", "facility_code", "fr code", "registry code", "fid"]
NAME_HINTS = ["official_name", "official name", "facility name", "facility_name",
              "name", "provider name", "provider", "hospital", "facility"]
COUNTY_HINTS = ["county_name", "county", "county name"]


def detect_col(df, hints, required=False, label=""):
    lower = {c.lower().strip(): c for c in df.columns}
    for h in hints:
        if h in lower:
            return lower[h]
    for h in hints:  # partial match
        for lc, orig in lower.items():
            if h in lc:
                return orig
    if required:
        sys.exit(f"Could not find a {label} column. Columns are: {list(df.columns)}. "
                 f"Pass it explicitly with the matching --*-col option.")
    return None


def load_table(path):
    p = Path(path)
    if p.suffix.lower() in (".xlsx", ".xls"):
        return pd.read_excel(p, dtype=str)
    for enc in ("utf-8", "utf-8-sig", "latin-1"):
        try:
            return pd.read_csv(p, dtype=str, encoding=enc)
        except UnicodeDecodeError:
            continue
    sys.exit(f"Could not read {path}")


# --------------------------------------------------------------------------
# Normalisation
# --------------------------------------------------------------------------

STOPWORDS = {
    "ltd", "limited", "the", "and", "of", "co", "company", "kenya",
    "(", ")", "-", "&",
}
ABBREV = {
    "hosp": "hospital", "hsp": "hospital", "h/c": "health centre", "hc": "health centre",
    "center": "centre", "disp": "dispensary", "med": "medical", "mc": "medical centre",
    "st": "saint", "st.": "saint", "sub-county": "subcounty", "sub county": "subcounty",
    "mission": "mission", "ack": "ack", "aic": "aic", "pcea": "pcea",
}


def norm_code(x):
    if pd.isna(x):
        return None
    s = re.sub(r"\D", "", str(x))
    if not s:
        return None
    return s.lstrip("0") or "0"   # "00123" and "123" compare equal


def norm_name(x):
    if pd.isna(x):
        return ""
    s = str(x).lower()
    s = s.replace("&", " and ")
    s = re.sub(r"[.'’`]", "", s)          # "A.I.C" -> "aic", "Mary's" -> "marys"
    s = re.sub(r"[^\w\s/]", " ", s)
    toks = []
    for t in s.split():
        t = ABBREV.get(t, t)
        if t not in STOPWORDS:
            toks.append(t)
    return " ".join(toks)


GENERIC = {
    "dispensary", "health", "centre", "medical", "clinic", "hospital", "nursing", "home",
    "maternity", "services", "service", "community", "saint", "mission", "subcounty",
    "county", "sub", "level", "care", "healthcare", "centres", "and", "gok", "gk",
    "referral", "teaching", "district", "specialist", "specialty", "family", "plc",
    "dental", "eye", "general", "memorial", "annex", "annexe", "branch", "cottage",
}
FACILITY_KIND = ["dispensary", "health centre", "hospital", "clinic", "nursing home",
                 "maternity", "medical centre"]


def distinctive(name_n, county_n=""):
    """Non-generic words of a normalised name, minus the county name itself."""
    return frozenset(t for t in name_n.split()
                     if t not in GENERIC and len(t) > 1 and t.replace(" ", "") != county_n)


def first_distinctive(name_n, county_n=""):
    for t in name_n.split():
        if t not in GENERIC and len(t) > 1 and t != county_n:
            return t
    return None


def same_kind(a, b):
    """False when both names state a facility kind and the kinds differ
    (so 'X Dispensary' never matches 'X Hospital')."""
    ka = {k for k in FACILITY_KIND if k in a}
    kb = {k for k in FACILITY_KIND if k in b}
    return not ka or not kb or bool(ka & kb)


def norm_county(x):
    if pd.isna(x):
        return ""
    s = str(x).lower()
    s = re.sub(r"\bcounty\b", "", s)
    s = re.sub(r"[^a-z]", "", s)
    return {"nairobicity": "nairobi", "muranga": "muranga", "tharakanithi": "tharakanithi",
            "elgeyomarakwet": "elgeyomarakwet", "homabay": "homabay"}.get(s, s)


# --------------------------------------------------------------------------
# 1. fetch-kmhfl
# --------------------------------------------------------------------------

KMHFL_FIELDS = [
    "code", "name", "official_name", "county_name", "sub_county_name", "ward_name",
    "keph_level_name", "facility_type_name", "facility_type_parent", "owner_name",
    "owner_type_name", "operation_status_name", "regulatory_body_name",
    "number_of_beds", "number_of_cots", "open_whole_day", "lat_long",
    "official_mobile", "official_email", "official_landline", "town_name", "approved",
]


def cmd_fetch_kmhfl(a):
    import requests

    url = a.base_url.rstrip("/") + "/api/facilities/facilities/"
    headers = {"Accept": "application/json"}
    if a.token:
        headers["Authorization"] = f"Bearer {a.token}"
    params = {"format": "json", "page_size": a.page_size, "page": 1}
    if a.fields:
        params["fields"] = ",".join(KMHFL_FIELDS)

    rows, page = [], 1
    while True:
        params["page"] = page
        r = requests.get(url, headers=headers, params=params, timeout=60)
        if r.status_code in (401, 403):
            sys.exit(
                f"API returned {r.status_code}. The KMHFR API needs a token.\n"
                "Options: (a) log in at the KMHFR site, open browser dev tools > Network, copy the\n"
                "'Authorization: Bearer ...' value from any API request and pass --token; or\n"
                "(b) use the site's export button to download CSV/Excel and skip this step.")
        r.raise_for_status()
        data = r.json()
        results = data.get("results", data if isinstance(data, list) else [])
        rows.extend(results)
        total = data.get("count", "?")
        print(f"page {page}: {len(rows)}/{total}", file=sys.stderr)
        if not data.get("next") or not results:
            break
        page += 1
        time.sleep(a.delay)

    df = pd.json_normalize(rows)
    keep = [c for c in KMHFL_FIELDS if c in df.columns]
    df = df[keep + [c for c in df.columns if c not in keep]] if keep else df
    df.to_csv(a.out, index=False)
    print(f"Saved {len(df)} facilities to {a.out}")


# --------------------------------------------------------------------------
# fetch-dha / fetch-sha  (public sources that worked in Nov 2026)
# --------------------------------------------------------------------------

UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36"
SHA_COUNTIES = (
    "baringo bomet bungoma busia elgeyo-marakwet embu garissa homa-bay isiolo kajiado "
    "kakamega kericho kiambu kilifi kirinyaga kisii kisumu kitui kwale laikipia lamu "
    "machakos makueni mandera marsabit meru migori mombasa muranga nairobi nakuru nandi "
    "narok nyamira nyandarua nyeri samburu siaya taita-taveta tana-river tharaka-nithi "
    "trans-nzoia turkana uasin-gishu vihiga wajir west-pokot").split()


def cmd_fetch_dha(a):
    """Facilities using a DHA-certified system, from the API behind certification.dha.go.ke."""
    import requests
    r = requests.get(a.url, headers={"User-Agent": UA, "Accept": "application/json"}, timeout=120)
    r.raise_for_status()
    data = r.json()["data"]
    df = pd.DataFrame(data["facilities"])
    df.to_csv(a.out, index=False)
    print(f"Saved {len(df)} DHA onboarded facility rows to {a.out}  (portal counts: {data.get('counts')})")


def cmd_fetch_sha(a):
    """SHA contracted facilities, one page per county on sha.go.ke."""
    import html as htmlmod
    import requests
    rows, hdr = [], None
    for c in SHA_COUNTIES:
        url = f"https://www.sha.go.ke/contracted-facilities-{c}"
        r = requests.get(url, headers={"User-Agent": UA}, timeout=90)
        if r.status_code != 200:
            print(f"  {c}: HTTP {r.status_code}, skipped", file=sys.stderr)
            continue
        n = 0
        for t in re.findall(r"<table.*?</table>", r.text, re.S):
            for tr in re.findall(r"<tr.*?</tr>", t, re.S):
                cells = [htmlmod.unescape(re.sub(r"<[^>]+>", "", x)).strip()
                         for x in re.findall(r"<t[hd][^>]*>(.*?)</t[hd]>", tr, re.S)]
                if cells and cells[0].lower().startswith("registration"):
                    hdr = cells
                elif hdr and len(cells) == len(hdr):
                    rows.append(cells)
                    n += 1
        print(f"  {c}: {n}", file=sys.stderr)
        time.sleep(a.delay)
    if not rows:
        sys.exit("No rows found; the SHA site layout may have changed.")
    df = pd.DataFrame(rows, columns=hdr).drop_duplicates(subset=["Registration No.", "Name"])
    df.to_csv(a.out, index=False)
    print(f"Saved {len(df)} SHA contracted facilities to {a.out}")


# --------------------------------------------------------------------------
# 2. extract-pdf
# --------------------------------------------------------------------------

def cmd_extract_pdf(a):
    import pdfplumber

    frames, header = [], None
    with pdfplumber.open(a.pdf) as pdf:
        for i, page in enumerate(pdf.pages, 1):
            for tbl in page.extract_tables():
                tbl = [[(c or "").replace("\n", " ").strip() for c in row] for row in tbl if row]
                if not tbl:
                    continue
                first = [c.lower() for c in tbl[0]]
                looks_like_header = any(
                    k in " ".join(first) for k in ("name", "facility", "code", "county"))
                if looks_like_header:
                    header = tbl[0]
                    body = tbl[1:]
                else:
                    body = tbl
                if header and all(len(r) == len(header) for r in body):
                    frames.append(pd.DataFrame(body, columns=header))
                else:
                    frames.append(pd.DataFrame(body))
            print(f"page {i}/{len(pdf.pages)}", file=sys.stderr, end="\r")
    if not frames:
        sys.exit("No tables found. If the PDF is scanned, run OCR first (e.g. ocrmypdf).")
    df = pd.concat(frames, ignore_index=True)
    df = df.dropna(how="all")
    df.to_csv(a.out, index=False)
    print(f"\nSaved {len(df)} rows to {a.out}. Check the column headers before matching.")


# --------------------------------------------------------------------------
# 3. match
# --------------------------------------------------------------------------

def prep(df, code_col, name_col, county_col, tag):
    out = pd.DataFrame(index=df.index)
    out[f"{tag}_code"] = df[code_col].map(norm_code) if code_col else None
    out[f"{tag}_name_n"] = df[name_col].map(norm_name) if name_col else ""
    out[f"{tag}_county_n"] = df[county_col].map(norm_county) if county_col else ""
    return out


def link(master, mkeys, other, okeys, threshold, label, core_min=85):
    """Return a Series (index = master rows) with the matched 'other' row index or NaN,
    and a Series with the match method."""
    from rapidfuzz import fuzz, process

    matched = pd.Series(pd.NA, index=master.index, dtype="object")
    method = pd.Series("", index=master.index, dtype="object")
    score = pd.Series(pd.NA, index=master.index, dtype="object")

    # a) exact code
    codes = okeys["o_code"].dropna()
    code_to_idx = dict(zip(codes.values, codes.index))
    for i, c in mkeys["m_code"].items():
        if c and c in code_to_idx:
            matched[i] = code_to_idx[c]
            method[i] = "code"
            score[i] = 100

    # b) fuzzy name, blocked by county where both sides have one
    used = set(matched.dropna().tolist())
    remaining = okeys.loc[~okeys.index.isin(used)]
    if remaining.empty:
        return matched, method, score
    by_county = {k: g for k, g in remaining.groupby("o_county_n")}
    all_names = remaining["o_name_n"]

    todo = mkeys.index[matched.isna() & (mkeys["m_name_n"] != "")]
    for n, i in enumerate(todo, 1):
        nm, cty = mkeys.at[i, "m_name_n"], mkeys.at[i, "m_county_n"]
        if cty and cty in by_county:
            pool = by_county[cty]["o_name_n"]
        elif cty and "" in by_county:
            pool = by_county[""]["o_name_n"]  # other side has no county info
        else:
            pool = all_names
        if pool.empty:
            continue
        # Whole-name score must pass AND the distinctive words must agree, so that
        # "MAAWI MEDICAL CENTRE" is not taken for "MANAL MEDICAL CENTRE LIMITED".
        core_m = " ".join(sorted(distinctive(nm, cty)))
        best = None
        for cand in process.extract(nm, pool.to_dict(), scorer=fuzz.token_sort_ratio,
                                    score_cutoff=threshold, limit=5):
            core_o = " ".join(sorted(distinctive(cand[0], cty)))
            if not core_m or not core_o or fuzz.token_set_ratio(core_m, core_o) >= core_min:
                best = cand
                break
        if best:
            _, sc, j = best
            matched[i] = j
            method[i] = "name+county" if cty and cty in by_county else "name"
            score[i] = round(sc, 1)
        elif cty and cty in by_county:
            # Fallback: same county, and the distinctive words (place/proper names) of one
            # name are all contained in the other, e.g. "RAM HOSPITAL LTD KISII" vs
            # "RAM HOSPITAL LIMITED". Accept only if exactly one candidate qualifies.
            core = distinctive(nm, cty)
            first = first_distinctive(nm, cty)
            taken = set(matched.dropna().tolist())
            if core:
                hits = [j for j, on in pool.items()
                        if j not in taken
                        and (oc := distinctive(on, cty))
                        and first_distinctive(on, cty) == first
                        and (core <= oc or oc <= core)
                        and same_kind(nm, on)
                        and fuzz.token_set_ratio(nm, on) >= 90]
                if len(hits) == 1:
                    matched[i] = hits[0]
                    method[i] = "core-name+county"
                    score[i] = round(fuzz.token_set_ratio(nm, pool[hits[0]]), 1)
        if n % 2000 == 0:
            print(f"  {label}: fuzzy {n}/{len(todo)}", file=sys.stderr)
    return matched, method, score


def cmd_match(a):
    from openpyxl.styles import Font, PatternFill
    from openpyxl.utils import get_column_letter

    master = load_table(a.master)
    onb = load_table(a.onboarded)

    mc = a.master_code_col or detect_col(master, CODE_HINTS)
    mn = a.master_name_col or detect_col(master, NAME_HINTS, True, "master name")
    mk = a.master_county_col or detect_col(master, COUNTY_HINTS)
    oc = a.onb_code_col or detect_col(onb, CODE_HINTS)
    on = a.onb_name_col or detect_col(onb, NAME_HINTS, True, "onboarded name")
    ok = a.onb_county_col or detect_col(onb, COUNTY_HINTS)
    print(f"master:    code={mc!r} name={mn!r} county={mk!r}  ({len(master)} rows)")
    print(f"onboarded: code={oc!r} name={on!r} county={ok!r}  ({len(onb)} rows)")

    mkeys = prep(master, mc, mn, mk, "m")
    okeys = prep(onb, oc, on, ok, "o")

    # Optional filters on the master list
    if a.only_operational:
        sc = detect_col(master, ["operation_status_name", "operation status", "status"])
        if sc:
            keep = master[sc].fillna("").str.lower().str.contains("operational")
            keep &= ~master[sc].fillna("").str.lower().str.contains("non")
            master, mkeys = master[keep], mkeys[keep]
            print(f"kept {len(master)} operational facilities")

    m_idx, m_method, m_score = link(master, mkeys, onb, okeys, a.threshold, "onboarded")

    result = master.copy()
    result["onboarded"] = m_idx.notna()
    result["onb_match_method"] = m_method
    result["onb_match_score"] = m_score
    sys_col = a.onb_system_col or detect_col(
        onb, ["system", "hmis", "emr", "vendor", "software", "product", "solution"])
    if sys_col:
        result["dha_system"] = m_idx.map(lambda j: onb.at[j, sys_col] if pd.notna(j) else "")
    result["onb_matched_name"] = m_idx.map(lambda j: onb.at[j, on] if pd.notna(j) else "")

    if a.sha:
        sha = load_table(a.sha)
        sc_ = a.sha_code_col or detect_col(sha, CODE_HINTS)
        sn = a.sha_name_col or detect_col(sha, NAME_HINTS, True, "SHA name")
        sk = a.sha_county_col or detect_col(sha, COUNTY_HINTS)
        print(f"sha:       code={sc_!r} name={sn!r} county={sk!r}  ({len(sha)} rows)")
        skeys = prep(sha, sc_, sn, sk, "o")
        s_idx, s_method, _ = link(master, mkeys, sha, skeys, a.threshold, "sha")
        result["sha_contracted"] = s_idx.notna()
        result["sha_match_method"] = s_method

    # Onboarded rows that never matched anything in the master list (data-quality check)
    used = set(m_idx.dropna().tolist())
    unmatched_onb = onb.loc[~onb.index.isin(used)]

    gap = result[~result["onboarded"]].copy()

    # Same name on the onboarded list but under a different county (border towns,
    # chain branches). Flag for a human check rather than auto-marking as onboarded.
    if ok and not unmatched_onb.empty:
        from rapidfuzz import fuzz, process
        upool = unmatched_onb[on].map(norm_name).to_dict()

        def other_county(nm):
            m = process.extractOne(norm_name(nm), upool, scorer=fuzz.token_sort_ratio,
                                   score_cutoff=97)
            if not m:
                return ""
            j = m[2]
            sysname = f" [{onb.at[j, sys_col]}]" if sys_col else ""
            return f"{onb.at[j, on]} ({onb.at[j, ok]}){sysname}"

        gap["possible_onboarded_other_county"] = gap[mn].map(other_county)
    if a.sha:
        gap = gap.sort_values("sha_contracted", ascending=False, kind="stable")
    review = result[(result["onb_match_method"].isin(["name", "name+county"])
                     & (pd.to_numeric(result["onb_match_score"], errors="coerce") < a.threshold + 8))
                    | (result["onb_match_method"] == "core-name+county")]

    # Summary tables
    lvl = a.level_col or detect_col(master, ["keph_level_name", "keph level", "level"])
    own = a.owner_col or detect_col(master, ["owner_type_name", "owner type", "owner_name", "ownership", "owner"])
    summaries = {}
    for label, col in (("county", mk), ("level", lvl), ("owner", own)):
        if col:
            g = result.groupby(result[col].fillna("(blank)"))
            t = pd.DataFrame({
                "facilities": g.size(),
                "onboarded": g["onboarded"].sum(),
            })
            t["not_onboarded"] = t["facilities"] - t["onboarded"]
            t["pct_not_onboarded"] = (t["not_onboarded"] / t["facilities"] * 100).round(1)
            if a.sha:
                t["sha_contracted_not_onboarded"] = g.apply(
                    lambda x: int((x["sha_contracted"] & ~x["onboarded"]).sum()))
            summaries[label] = t.sort_values("not_onboarded", ascending=False).reset_index()

    overview = [
        ("Master facilities", len(result)),
        ("Matched to onboarded list", int(result["onboarded"].sum())),
        ("  by facility code", int((result["onb_match_method"] == "code").sum())),
        ("  by fuzzy name", int(result["onb_match_method"].isin(["name", "name+county"]).sum())),
        ("  by distinctive words (same county)",
         int((result["onb_match_method"] == "core-name+county").sum())),
        ("NOT onboarded", len(gap)),
        ("Onboarded rows with no master match (check these)", len(unmatched_onb)),
        ("Fuzzy matches to review", len(review)),
        ("Fuzzy threshold used", a.threshold),
    ]
    if a.sha:
        overview.insert(5, ("NOT onboarded AND SHA-contracted (priority)",
                            int(gap["sha_contracted"].sum())))
    ov = pd.DataFrame(overview, columns=["metric", "value"])

    with pd.ExcelWriter(a.out, engine="openpyxl") as xw:
        ov.to_excel(xw, sheet_name="Overview", index=False)
        gap.to_excel(xw, sheet_name="Not onboarded", index=False)
        for k, t in summaries.items():
            t.to_excel(xw, sheet_name=f"By {k}", index=False)
        review.to_excel(xw, sheet_name="Review fuzzy matches", index=False)
        unmatched_onb.to_excel(xw, sheet_name="Onboarded not in master", index=False)
        result.to_excel(xw, sheet_name="All facilities", index=False)

        hdr_fill = PatternFill("solid", fgColor="1F3A5F")
        for ws in xw.book.worksheets:
            ws.freeze_panes = "A2"
            if ws.max_row > 1:
                ws.auto_filter.ref = ws.dimensions
            for cell in ws[1]:
                cell.font = Font(bold=True, color="FFFFFF")
                cell.fill = hdr_fill
            for i, col in enumerate(ws.iter_cols(min_row=1, max_row=min(ws.max_row, 200)), 1):
                width = max(len(str(c.value)) if c.value is not None else 0 for c in col)
                ws.column_dimensions[get_column_letter(i)].width = min(max(10, width + 2), 45)

    print("\n".join(f"{m}: {v}" for m, v in overview))
    print(f"\nWrote {a.out}")


# --------------------------------------------------------------------------

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)

    f = sub.add_parser("fetch-kmhfl", help="download master facility list from KMHFR API")
    f.add_argument("--base-url", default="https://api.kmhfl.health.go.ke")
    f.add_argument("--token", help="Bearer token (copy from browser dev tools if required)")
    f.add_argument("--page-size", type=int, default=500)
    f.add_argument("--delay", type=float, default=0.5, help="seconds between pages")
    f.add_argument("--fields", action="store_true", help="request only the key fields")
    f.add_argument("--out", default="kmhfl.csv")
    f.set_defaults(func=cmd_fetch_kmhfl)

    d = sub.add_parser("fetch-dha", help="download DHA onboarded facilities (public API)")
    d.add_argument("--url", default="https://service.dha.go.ke/api/public/registry/facilities")
    d.add_argument("--out", default="dha_onboarded.csv")
    d.set_defaults(func=cmd_fetch_dha)

    s = sub.add_parser("fetch-sha", help="scrape SHA contracted facilities (47 county pages)")
    s.add_argument("--delay", type=float, default=1.0)
    s.add_argument("--out", default="sha_contracted.csv")
    s.set_defaults(func=cmd_fetch_sha)

    e = sub.add_parser("extract-pdf", help="extract tables from a PDF list to CSV")
    e.add_argument("pdf")
    e.add_argument("--out", default="extracted.csv")
    e.set_defaults(func=cmd_extract_pdf)

    m = sub.add_parser("match", help="build the not-onboarded list")
    m.add_argument("--master", required=True, help="KMHFR facility list (CSV/XLSX)")
    m.add_argument("--onboarded", required=True, help="DHA onboarded facilities (CSV/XLSX)")
    m.add_argument("--sha", help="SHA contracted facilities (CSV/XLSX), optional")
    m.add_argument("--out", default="dha_gap.xlsx")
    m.add_argument("--threshold", type=float, default=88, help="fuzzy name score cutoff 0-100")
    m.add_argument("--only-operational", action="store_true",
                   help="drop facilities not marked Operational in the master list")
    for side in ("master", "onb", "sha"):
        for what in ("code", "name", "county"):
            m.add_argument(f"--{side}-{what}-col")
    m.add_argument("--onb-system-col", help="column naming the certified HMIS/EMR")
    m.add_argument("--level-col")
    m.add_argument("--owner-col")
    m.set_defaults(func=cmd_match)

    a = ap.parse_args()
    a.func(a)


if __name__ == "__main__":
    main()
