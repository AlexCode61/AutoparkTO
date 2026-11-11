"""Приложение «Автопарк-ТО»: учёт автомобилей и контроль сроков ТО."""
from pathlib import Path

from flask import Flask

from . import db


def create_app(config=None):
    app = Flask(__name__, instance_relative_config=True)
    Path(app.instance_path).mkdir(parents=True, exist_ok=True)
    app.config.from_mapping(
        SECRET_KEY="dev-change-me",
        DATABASE=str(Path(app.instance_path) / "avtopark.sqlite"),
    )
    if config:
        app.config.update(config)

    db.init_app(app)
    with app.app_context():
        db.init_db()

    from . import cars
    app.register_blueprint(cars.bp)

    @app.cli.command("seed")
    def seed_command():
        """Заполнить базу тестовыми данными."""
        from .seed import seed
        seed()
        print("Тестовые данные добавлены.")

    return app
