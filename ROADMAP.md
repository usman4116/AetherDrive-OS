# Verification checklist
- [x] Capture product requirements, candidate snapshots and SDK tooling. Evidence in docs and scripts/build.
- [x] Build the native diagnostic package and run host checks on motion, import, OBD parsing and the included graph. See TEST_REPORT.md.
- [ ] Finish independent component audits and benchmark on ARM panels.
- [ ] Verify first-run UI across densities, profiles, interactive graphics, theme continuity and recovery. Add GLB loader only after file and licensing validation.
- [ ] Validate motion against synchronized recorded GNSS and independent heading. Test queues, restarts, GPS loss and stationary drift on hardware.
- [ ] Evaluate MapLibre with offline styles and BRouter car profiles on regional storage. Validate routing restrictions before field use.
- [ ] Qualify Android Auto separately on USB and wireless. Obtain authorized CarPlay equipment and test. Never infer projection from the presence of another app.
- [ ] Verify adapter reconnects, interruptions, audio focus, launcher exit, data deletion and memory use. Add instrumentation, thermal degradation and storage migration tests.
- [ ] Complete security review, replacement and rollback testing. Sign with an owner-controlled release key and publish only qualified builds.
