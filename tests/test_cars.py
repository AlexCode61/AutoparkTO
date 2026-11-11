import pytest

from app import create_app
from app.seed import seed


@pytest.fixture()
def client(tmp_path):
    app = create_app({"TESTING": True, "DATABASE": str(tmp_path / "t.sqlite")})
    with app.app_context():
        seed()
    return app.test_client()


def test_list_shows_cars(client):
    r = client.get("/cars")
    assert r.status_code == 200
    assert "А123ВС 77" in r.get_data(as_text=True)


def test_search(client):
    html = client.get("/cars?q=Kia").get_data(as_text=True)
    assert "Rio" in html and "Vesta" not in html


def test_card_has_plan_and_history(client):
    html = client.get("/cars/1").get_data(as_text=True)
    assert "Замена масла" in html and "История обслуживания" in html


def test_missing_car_404(client):
    assert client.get("/cars/999").status_code == 404
