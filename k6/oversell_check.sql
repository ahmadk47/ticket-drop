SELECT 'seat in two live orders' AS problem, oi.event_seat_id AS seat, count(*) AS orders
FROM TD_ORDER_ITEM oi
JOIN TD_CUSTOMER_ORDER o ON o.id = oi.order_id
WHERE o.status IN ('PENDING_PAYMENT', 'PAID')
GROUP BY oi.event_seat_id
HAVING count(*) > 1
UNION ALL
SELECT 'more seats taken than exist', es.event_id, count(*)
FROM TD_EVENT_SEAT es
WHERE es.status IN ('HELD', 'SOLD')
GROUP BY es.event_id
HAVING count(*) > (SELECT count(*) FROM TD_EVENT_SEAT all_seats WHERE all_seats.event_id = es.event_id);
