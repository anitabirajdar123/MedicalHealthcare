-- Phase 12: Notification module
-- Transactional outbox for outbound messages plus reusable templates.

CREATE TABLE notification_templates (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    hospital_id UUID REFERENCES hospitals(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL UNIQUE,
    channel VARCHAR(50) NOT NULL,
    subject VARCHAR(255),
    body VARCHAR(4000) NOT NULL,
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    hospital_id UUID REFERENCES hospitals(id) ON DELETE SET NULL,
    channel VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    recipient VARCHAR(255) NOT NULL,
    recipient_user_id UUID,
    subject VARCHAR(255),
    body VARCHAR(4000) NOT NULL,
    template_code VARCHAR(100),
    reference_type VARCHAR(50),
    reference_id UUID,
    attempts INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL DEFAULT 5,
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_error VARCHAR(1000),
    sent_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_notifications_attempts CHECK (attempts >= 0 AND attempts <= max_attempts)
);

-- The dispatcher polls for due PENDING rows ordered by next_attempt_at; this index serves it directly.
CREATE INDEX idx_notifications_dispatch ON notifications(status, next_attempt_at);
CREATE INDEX idx_notifications_recipient_user ON notifications(recipient_user_id);
CREATE INDEX idx_notifications_reference ON notifications(reference_type, reference_id);
CREATE INDEX idx_notifications_hospital ON notifications(hospital_id);

INSERT INTO notification_templates (code, channel, subject, body, description) VALUES
    ('APPOINTMENT_REMINDER_EMAIL', 'EMAIL', 'Appointment reminder',
     'Dear {{patientName}}, this is a reminder of your appointment with {{doctorName}} on {{appointmentDate}} at {{appointmentTime}}.',
     'Sent ahead of a scheduled appointment'),
    ('APPOINTMENT_REMINDER_SMS', 'SMS', NULL,
     'Reminder: appointment with {{doctorName}} on {{appointmentDate}} at {{appointmentTime}}.',
     'Short reminder ahead of a scheduled appointment'),
    ('LAB_REPORT_READY_EMAIL', 'EMAIL', 'Your lab report is ready',
     'Dear {{patientName}}, your {{testName}} report is now available. Please log in to the patient portal to download it.',
     'Sent when a lab report is released to the patient'),
    ('INVOICE_GENERATED_EMAIL', 'EMAIL', 'Invoice {{invoiceNumber}}',
     'Dear {{patientName}}, invoice {{invoiceNumber}} for {{amount}} has been generated. Thank you for choosing us.',
     'Sent when an invoice is raised'),
    ('LOW_STOCK_ALERT_EMAIL', 'EMAIL', 'Low stock alert',
     'Item {{itemName}} in {{warehouseName}} has fallen to {{quantityOnHand}}, at or below its reorder level of {{reorderLevel}}.',
     'Sent to stores staff when an item needs reordering');
