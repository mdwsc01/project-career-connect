ALTER TABLE interview_requests
    DROP CHECK ck_interviews_status,
    ADD CONSTRAINT ck_interviews_status
        CHECK (status IN ('PENDING', 'FORWARDED', 'ACCEPTED', 'DECLINED', 'CANCELLED')),
    ADD COLUMN forwarded_at DATETIME NULL,
    ADD COLUMN decline_reason VARCHAR(500) NULL;
