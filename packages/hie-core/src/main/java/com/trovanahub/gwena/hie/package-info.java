/**
 * GWENA HIE core: the native AfyaLink/HIE integration of GWENA HMIS.
 *
 * <p>Design rules (see docs/adr/0001-native-integration-core.md):
 *
 * <ul>
 *   <li>An in-process library, never a network hop or standalone service.
 *   <li>No Spring, database or UI coupling. Everything environmental is a port in {@code
 *       com.trovanahub.gwena.hie.port}; the only third-party dependency is the SLF4J API.
 *   <li>Official AfyaLink APIs only. No endpoint, field or code is added without a DHA source
 *       reference; unknowns are marked {@code TODO(DHA-SPEC)} and tracked in docs/open-questions.md.
 * </ul>
 */
package com.trovanahub.gwena.hie;
