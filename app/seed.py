"""Тестовые данные для разработки и демонстрации."""
from .db import get_db

CARS = [
    ("А123ВС 77", "Lada", "Vesta", "XTAGFL110LY123456", 48200, "2022-03-14"),
    ("В456ЕК 77", "Hyundai", "Solaris", "Z94CB41BACR654321", 91500, "2020-06-01"),
    ("Е789ТХ 50", "Kia", "Rio", "Z94C241BAMR112233", 23100, "2024-01-20"),
    ("К321МН 77", "Volkswagen", "Polo", "XW8ZZZ61ZKG445566", 67800, "2021-09-09"),
]
PLANS = [  # (индекс авто, работа, км, дней, дата, пробег, статус)
    (0, "Замена масла и фильтров", 10000, 365, "2026-03-01", 40000, "planned"),
    (0, "Проверка тормозной системы", 20000, 365, "2025-11-15", 30000, "planned"),
    (1, "Замена масла и фильтров", 10000, 365, "2025-10-10", 80000, "planned"),
    (2, "Замена масла и фильтров", 10000, 365, "2026-01-20", 20000, "done"),
    (3, "Замена ремня ГРМ", 60000, 1825, "2022-05-05", 10000, "in_progress"),
]
HISTORY = [  # (индекс авто, дата, пробег, работа, комментарий)
    (0, "2026-03-01", 40000, "Замена масла и фильтров", "Масло 5W-30"),
    (0, "2025-11-15", 30000, "Проверка тормозной системы", "Колодки в норме"),
    (1, "2025-10-10", 80000, "Замена масла и фильтров", ""),
    (2, "2026-01-20", 20000, "Замена масла и фильтров", "Плановое ТО"),
    (3, "2022-05-05", 10000, "Замена ремня ГРМ", "Заменён комплект"),
]


def seed():
    db = get_db()
    if db.execute("SELECT COUNT(*) FROM cars").fetchone()[0]:
        return
    ids = []
    for c in CARS:
        cur = db.execute(
            "INSERT INTO cars (plate, brand, model, vin, mileage, in_service_date) VALUES (?,?,?,?,?,?)", c
        )
        ids.append(cur.lastrowid)
    for i, work, km, days, d, m, st in PLANS:
        db.execute(
            "INSERT INTO maintenance_plans (car_id, work_name, interval_km, interval_days, last_date, last_mileage, status)"
            " VALUES (?,?,?,?,?,?,?)", (ids[i], work, km, days, d, m, st))
    for i, d, m, work, com in HISTORY:
        db.execute(
            "INSERT INTO maintenance_records (car_id, done_date, mileage, work_type, comment) VALUES (?,?,?,?,?)",
            (ids[i], d, m, work, com))
    db.commit()
