"""Налаштування логування."""

import logging

from app.core.config import Settings

LOGGER_NAME = "automate"


def configure_logging(settings: Settings) -> logging.Logger:
    logging.basicConfig(
        level=settings.log_level,
        format="%(asctime)s %(levelname)s [%(name)s] %(message)s",
    )
    return logging.getLogger(LOGGER_NAME)


def get_logger() -> logging.Logger:
    return logging.getLogger(LOGGER_NAME)
