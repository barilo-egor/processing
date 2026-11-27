-- Валюта API-клиента: определяет, каких мерчантов можно клиенту включать.
-- Существующие клиенты рублёвые.
ALTER TABLE client
    ADD COLUMN fiat_currency VARCHAR(32) NOT NULL DEFAULT 'RUB';
