"""Страницы автомобилей: список и карточка."""
from flask import Blueprint, abort, redirect, render_template, request, url_for

from .db import get_db

bp = Blueprint("cars", __name__)

STATUS_NAMES = {"planned": "Запланировано", "in_progress": "Выполняется", "done": "Выполнено"}


@bp.route("/")
def index():
    return redirect(url_for("cars.car_list"))


@bp.route("/cars")
def car_list():
    q = request.args.get("q", "").strip()
    sql = "SELECT * FROM cars"
    params = ()
    if q:
        sql += " WHERE plate LIKE ? OR brand LIKE ? OR model LIKE ? OR vin LIKE ?"
        params = (f"%{q}%",) * 4
    cars = get_db().execute(sql + " ORDER BY plate", params).fetchall()
    return render_template("car_list.html", cars=cars, q=q)


@bp.route("/cars/<int:car_id>")
def car_detail(car_id):
    db = get_db()
    car = db.execute("SELECT * FROM cars WHERE id = ?", (car_id,)).fetchone()
    if car is None:
        abort(404)
    plans = db.execute(
        "SELECT * FROM maintenance_plans WHERE car_id = ? ORDER BY work_name", (car_id,)
    ).fetchall()
    history = db.execute(
        "SELECT * FROM maintenance_records WHERE car_id = ? ORDER BY done_date DESC", (car_id,)
    ).fetchall()
    return render_template(
        "car_detail.html", car=car, plans=plans, history=history, status_names=STATUS_NAMES
    )
