-- Mock-данные для реестра оборудования (tech-item-service).
-- Источник: docs/Бэклог.md, «Приложение 1 – Реестр оборудования предприятия».
--
-- Скрипт идемпотентен: сначала очищает таблицы (с перезапуском последовательности id),
-- затем вставляет 20 записей из приложения 1. Повторный запуск безопасен.
--
-- Очищаются обе таблицы (equipment и maintenance_record), т.к. maintenance_record
-- ссылается на equipment внешним ключом — TRUNCATE только equipment дал бы ошибку.
--
-- Запуск (из корня репозитория, БД поднята через `docker compose up -d`):
--   docker compose exec -T postgres psql -U postgres -d tech_item_service < backend/src/test/resources/mock.sql
--
-- Примечание: next_maintenance_date задаётся относительно CURRENT_DATE, чтобы статусы ТО
-- (OK / DUE_SOON / OVERDUE) оставались осмысленными при любом запуске скрипта.
-- У части станков дата не назначена (NULL) — статус OK. Часть имеет записи в истории
-- maintenance_record (поле hasMaintenanceRecords = true, сортировка «новые → старые»).

TRUNCATE TABLE maintenance_record, equipment RESTART IDENTITY;

INSERT INTO equipment (name, type, inventory_number, next_maintenance_date) VALUES
  ('16К20',      'LATHE',    '001', CURRENT_DATE -  3),  -- OVERDUE
  ('6Р12',       'MILLING',  '002', CURRENT_DATE +  2),  -- DUE_SOON
  ('2Н135',      'DRILLING', '003', CURRENT_DATE - 10),  -- OVERDUE
  ('3Б722',      'GRINDING', '004', CURRENT_DATE +  5),  -- DUE_SOON
  ('16К20',      'LATHE',    '005', CURRENT_DATE + 30),  -- OK
  ('16К20',      'LATHE',    '006', NULL),
  ('1К62',       'LATHE',    '007', CURRENT_DATE +  6),  -- DUE_SOON
  ('1К62',       'LATHE',    '008', NULL),
  ('16К25',      'LATHE',    '009', CURRENT_DATE + 15),  -- OK
  ('16К20П',     'LATHE',    '010', CURRENT_DATE -  1),  -- OVERDUE
  ('6Р12',       'MILLING',  '011', NULL),
  ('6Р13',       'MILLING',  '012', CURRENT_DATE + 21),  -- OK
  ('6Р82',       'MILLING',  '013', CURRENT_DATE +  7),  -- DUE_SOON
  ('6Р83',       'MILLING',  '014', NULL),
  ('2Н135',      'DRILLING', '015', CURRENT_DATE -  5),  -- OVERDUE
  ('2Н125',      'DRILLING', '016', NULL),
  ('2Н150',      'DRILLING', '017', CURRENT_DATE + 40),  -- OK
  ('3Г71',       'GRINDING', '018', CURRENT_DATE +  4),  -- DUE_SOON
  ('3Д711ВФ11',  'GRINDING', '019', NULL),
  ('3М151',      'GRINDING', '020', CURRENT_DATE + 60);  -- OK

-- История обслуживания (идентификаторы equipment 1..20 соответствуют порядку вставки выше).
INSERT INTO maintenance_record (equipment_id, maintenance_date, description) VALUES
  (1,  CURRENT_DATE - 30, 'Замена масла в редукторе'),
  (1,  CURRENT_DATE - 15, 'Ревизия шпинделя'),
  (2,  CURRENT_DATE - 20, 'Замена ремней привода'),
  (3,  CURRENT_DATE - 40, 'Смазка направляющих'),
  (4,  CURRENT_DATE - 25, 'Балансировка шлифовального круга'),
  (4,  CURRENT_DATE -  5, 'Правка шлифовального круга'),
  (5,  CURRENT_DATE - 10, 'Плановое техническое обслуживание'),
  (7,  CURRENT_DATE - 45, 'Замена подшипников'),
  (9,  CURRENT_DATE - 35, 'Проверка электрооборудования'),
  (9,  CURRENT_DATE - 12, 'Замена масла в гидросистеме'),
  (12, CURRENT_DATE - 28, 'Профилактическая чистка и смазка'),
  (13, CURRENT_DATE - 18, 'Замена консистентной смазки'),
  (18, CURRENT_DATE - 50, 'Ремонт гидравлического привода'),
  (18, CURRENT_DATE -  8, 'Замена масляных фильтров');