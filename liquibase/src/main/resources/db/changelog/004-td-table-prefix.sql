--liquibase formatted sql

--changeset ahmadk47:007-td-table-prefix
ALTER TABLE venue           RENAME TO TD_VENUE;
ALTER TABLE venue_section   RENAME TO TD_VENUE_SECTION;
ALTER TABLE seat            RENAME TO TD_SEAT;
ALTER TABLE event           RENAME TO TD_EVENT;
ALTER TABLE event_price     RENAME TO TD_EVENT_PRICE;
ALTER TABLE customer_order  RENAME TO TD_CUSTOMER_ORDER;
ALTER TABLE event_seat      RENAME TO TD_EVENT_SEAT;
ALTER TABLE order_item      RENAME TO TD_ORDER_ITEM;
ALTER TABLE promo_code      RENAME TO TD_PROMO_CODE;
ALTER TABLE integration_log RENAME TO TD_INTEGRATION_LOG;
ALTER TABLE app_user        RENAME TO TD_APP_USER;
