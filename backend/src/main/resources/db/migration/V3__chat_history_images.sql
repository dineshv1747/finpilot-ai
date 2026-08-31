-- Add image support to chat_history for receipt scanning
ALTER TABLE chat_history
ADD COLUMN image_base64 TEXT,
ADD COLUMN image_mime_type VARCHAR(50);
