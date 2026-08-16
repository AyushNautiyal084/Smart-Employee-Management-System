-- =============================================================================
-- V10: Add shift time snapshot columns to attendance
--
-- The Attendance JPA entity maps shiftStartTime/shiftEndTime (LocalTime) to
-- shift_start_time / shift_end_time, but V3's CREATE TABLE attendance never
-- defined them. The prod profile validates schema against the entities
-- (ddl-auto: validate), so the DB was missing these columns and the backend
-- failed to boot with "Schema-validation: missing column [shift_end_time]".
--
-- Snapshot of the scheduled shift's start/end at punch time, so historical
-- attendance rows keep the shift schedule that was in effect that day even if
-- the shift definition later changes.
-- =============================================================================

ALTER TABLE attendance ADD COLUMN shift_start_time TIME;
ALTER TABLE attendance ADD COLUMN shift_end_time TIME;

COMMENT ON COLUMN attendance.shift_start_time IS
    'Scheduled shift start time snapshotted at the time of the attendance record';
COMMENT ON COLUMN attendance.shift_end_time IS
    'Scheduled shift end time snapshotted at the time of the attendance record';
