USE dineslot_db;

DELETE FROM reservations;
DELETE FROM waitlist_entries;

ALTER TABLE reservations AUTO_INCREMENT = 1;
ALTER TABLE waitlist_entries AUTO_INCREMENT = 1;

UPDATE restaurants
SET open_time = '00:00:00',
    close_time = '23:59:00'
WHERE name = 'Paradise Biryani';

UPDATE restaurant_tables
SET status = 'AVAILABLE';

SELECT 'DineSlot demo reset completed successfully' AS message;