-- Mock-данные для реестра оборудования (tech-item-service).
-- Источник: docs/Бэклог.md, «Приложение 1 – Реестр оборудования предприятия».
--
-- Скрипт идемпотентен: сначала очищает таблицу (с перезапуском последовательности id),
-- затем вставляет 20 записей из приложения 1. Повторный запуск безопасен.
--
-- Запуск (из корня репозитория, БД поднята через `docker compose up -d`):
--   docker compose exec -T postgres psql -U postgres -d tech_item_service < backend/src/test/resources/mock.sql
--
-- Примечание: поле next_maintenance_date в приложении 1 не задано, поэтому заполнено NULL.
--   Для ручной проверки планирования ТО можно задать даты, например:
--   UPDATE equipment SET next_maintenance_date = DATE '2026-12-05' WHERE inventory_number = '001';

TRUNCATE TABLE equipment RESTART IDENTITY;

INSERT INTO equipment (name, type, inventory_number, next_maintenance_date) VALUES
  ('16К20',      'LATHE',    '001', NULL),
  ('6Р12',       'MILLING',  '002', NULL),
  ('2Н135',      'DRILLING', '003', NULL),
  ('3Б722',      'GRINDING', '004', NULL),
  ('16К20',      'LATHE',    '005', NULL),
  ('16К20',      'LATHE',    '006', NULL),
  ('1К62',       'LATHE',    '007', NULL),
  ('1К62',       'LATHE',    '008', NULL),
  ('16К25',      'LATHE',    '009', NULL),
  ('16К20П',     'LATHE',    '010', NULL),
  ('6Р12',       'MILLING',  '011', NULL),
  ('6Р13',       'MILLING',  '012', NULL),
  ('6Р82',       'MILLING',  '013', NULL),
  ('6Р83',       'MILLING',  '014', NULL),
  ('2Н135',      'DRILLING', '015', NULL),
  ('2Н125',      'DRILLING', '016', NULL),
  ('2Н150',      'DRILLING', '017', NULL),
  ('3Г71',       'GRINDING', '018', NULL),
  ('3Д711ВФ11',  'GRINDING', '019', NULL),
  ('3М151',      'GRINDING', '020', NULL);