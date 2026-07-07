USE dineslot_db;

SET FOREIGN_KEY_CHECKS = 0;

DELETE FROM reservations;
DELETE FROM waitlist_entries;
DELETE FROM menu_items;
DELETE FROM restaurant_tables;
DELETE FROM restaurants;

ALTER TABLE reservations AUTO_INCREMENT = 1;
ALTER TABLE waitlist_entries AUTO_INCREMENT = 1;
ALTER TABLE menu_items AUTO_INCREMENT = 1;
ALTER TABLE restaurant_tables AUTO_INCREMENT = 1;
ALTER TABLE restaurants AUTO_INCREMENT = 1;

SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO restaurants
(name, area, cuisine, address, open_time, close_time, average_cost_for_two, rating,
 is_family_friendly, has_parking, has_ac, is_approved)
VALUES
-- Gachibowli
('Paradise Biryani', 'Gachibowli', 'Biryani', 'Gachibowli Main Road', '00:00:00', '23:59:00', 600, 4.5, true, true, true, true),
('Telangana Spice House', 'Gachibowli', 'Telangana', 'Financial District Road', '10:00:00', '23:30:00', 750, 4.3, true, true, true, true),
('Urban Tandoor', 'Gachibowli', 'North Indian', 'DLF Street', '11:00:00', '23:00:00', 900, 4.4, true, true, true, true),
('Green Leaf Veg', 'Gachibowli', 'Pure Veg', 'Indira Nagar Gachibowli', '08:00:00', '22:30:00', 500, 4.2, true, true, true, true),
('Asian Bowl Express', 'Gachibowli', 'Chinese', 'ISB Road', '12:00:00', '23:45:00', 850, 4.1, true, false, true, true),

-- Madhapur
('Chutneys', 'Madhapur', 'South Indian', 'Madhapur Metro Road', '00:00:00', '23:59:00', 500, 4.4, true, true, true, true),
('Bawarchi Express', 'Madhapur', 'Biryani', 'Hitech City Road', '11:00:00', '23:30:00', 650, 4.2, true, true, true, true),
('Punjabi Rasoi', 'Madhapur', 'Punjabi', 'Image Gardens Road', '10:30:00', '23:00:00', 800, 4.3, true, true, true, true),
('Cafe Milano', 'Madhapur', 'Italian', 'Madhapur Main Road', '09:00:00', '23:00:00', 1200, 4.5, true, true, true, true),
('Sushi Street', 'Madhapur', 'Asian', 'Cyber Towers Lane', '12:00:00', '23:30:00', 1500, 4.4, false, true, true, true),

-- Kukatpally
('Pizza Hub', 'Kukatpally', 'Italian', 'KPHB Road', '00:00:00', '23:59:00', 800, 4.2, true, false, true, true),
('Rayalaseema Ruchulu', 'Kukatpally', 'Andhra', 'Forum Mall Road', '11:00:00', '23:30:00', 700, 4.3, true, true, true, true),
('Tiffin Box', 'Kukatpally', 'South Indian', 'KPHB Phase 3', '07:00:00', '22:00:00', 350, 4.1, true, true, false, true),
('Grill Nation', 'Kukatpally', 'Barbecue', 'Kukatpally Main Road', '12:00:00', '23:45:00', 1400, 4.6, true, true, true, true),
('Burger Bay', 'Kukatpally', 'Fast Food', 'JNTU Road', '10:00:00', '23:30:00', 550, 4.0, true, false, true, true);

-- Add 8 tables for every restaurant
INSERT INTO restaurant_tables (restaurant_id, table_number, capacity, status)
SELECT r.restaurant_id, CONCAT('T', n.n),
       CASE 
           WHEN n.n IN (1,2) THEN 2
           WHEN n.n IN (3,4,5) THEN 4
           ELSE 6
       END AS capacity,
       'AVAILABLE'
FROM restaurants r
JOIN (
    SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8
) n;

-- Paradise Biryani
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Chicken Biryani', 'Main Course', 299, 'NON_VEG', true, true, 20 FROM restaurants WHERE name='Paradise Biryani'
UNION ALL SELECT restaurant_id, 'Mutton Biryani', 'Main Course', 399, 'NON_VEG', true, true, 25 FROM restaurants WHERE name='Paradise Biryani'
UNION ALL SELECT restaurant_id, 'Paneer Biryani', 'Main Course', 249, 'VEG', true, false, 18 FROM restaurants WHERE name='Paradise Biryani'
UNION ALL SELECT restaurant_id, 'Apollo Fish', 'Starter', 349, 'NON_VEG', true, true, 18 FROM restaurants WHERE name='Paradise Biryani'
UNION ALL SELECT restaurant_id, 'Double Ka Meetha', 'Dessert', 129, 'VEG', true, false, 10 FROM restaurants WHERE name='Paradise Biryani'
UNION ALL SELECT restaurant_id, 'Sweet Lassi', 'Beverage', 99, 'VEG', false, false, 5 FROM restaurants WHERE name='Paradise Biryani';

-- Telangana Spice House
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Natu Kodi Pulusu', 'Main Course', 349, 'NON_VEG', true, true, 25 FROM restaurants WHERE name='Telangana Spice House'
UNION ALL SELECT restaurant_id, 'Gongura Mutton', 'Main Course', 429, 'NON_VEG', true, true, 28 FROM restaurants WHERE name='Telangana Spice House'
UNION ALL SELECT restaurant_id, 'Pachi Pulusu Rice', 'Main Course', 199, 'VEG', false, false, 12 FROM restaurants WHERE name='Telangana Spice House'
UNION ALL SELECT restaurant_id, 'Kodi Vepudu', 'Starter', 299, 'NON_VEG', true, false, 18 FROM restaurants WHERE name='Telangana Spice House'
UNION ALL SELECT restaurant_id, 'Jonna Roti Combo', 'Combo', 249, 'VEG', true, true, 15 FROM restaurants WHERE name='Telangana Spice House'
UNION ALL SELECT restaurant_id, 'Apricot Delight', 'Dessert', 149, 'VEG', false, false, 8 FROM restaurants WHERE name='Telangana Spice House';

-- Urban Tandoor
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Paneer Tikka', 'Starter', 249, 'VEG', true, false, 15 FROM restaurants WHERE name='Urban Tandoor'
UNION ALL SELECT restaurant_id, 'Chicken Tikka', 'Starter', 299, 'NON_VEG', true, true, 18 FROM restaurants WHERE name='Urban Tandoor'
UNION ALL SELECT restaurant_id, 'Butter Chicken', 'Main Course', 349, 'NON_VEG', true, true, 20 FROM restaurants WHERE name='Urban Tandoor'
UNION ALL SELECT restaurant_id, 'Paneer Butter Masala', 'Main Course', 279, 'VEG', true, false, 18 FROM restaurants WHERE name='Urban Tandoor'
UNION ALL SELECT restaurant_id, 'Garlic Naan', 'Bread', 69, 'VEG', true, false, 6 FROM restaurants WHERE name='Urban Tandoor'
UNION ALL SELECT restaurant_id, 'Gulab Jamun', 'Dessert', 99, 'VEG', false, false, 6 FROM restaurants WHERE name='Urban Tandoor';

-- Green Leaf Veg
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Veg Thali', 'Thali', 220, 'VEG', true, true, 15 FROM restaurants WHERE name='Green Leaf Veg'
UNION ALL SELECT restaurant_id, 'Paneer Fried Rice', 'Rice', 199, 'VEG', true, false, 12 FROM restaurants WHERE name='Green Leaf Veg'
UNION ALL SELECT restaurant_id, 'Mushroom Curry', 'Main Course', 229, 'VEG', false, true, 16 FROM restaurants WHERE name='Green Leaf Veg'
UNION ALL SELECT restaurant_id, 'Gobi Manchurian', 'Starter', 169, 'VEG', true, false, 12 FROM restaurants WHERE name='Green Leaf Veg'
UNION ALL SELECT restaurant_id, 'Curd Rice', 'Rice', 129, 'VEG', false, false, 8 FROM restaurants WHERE name='Green Leaf Veg'
UNION ALL SELECT restaurant_id, 'Fruit Custard', 'Dessert', 119, 'VEG', false, false, 8 FROM restaurants WHERE name='Green Leaf Veg';

-- Asian Bowl Express
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Veg Hakka Noodles', 'Noodles', 199, 'VEG', true, false, 12 FROM restaurants WHERE name='Asian Bowl Express'
UNION ALL SELECT restaurant_id, 'Chicken Schezwan Noodles', 'Noodles', 249, 'NON_VEG', true, true, 15 FROM restaurants WHERE name='Asian Bowl Express'
UNION ALL SELECT restaurant_id, 'Chilli Paneer', 'Starter', 229, 'VEG', true, false, 13 FROM restaurants WHERE name='Asian Bowl Express'
UNION ALL SELECT restaurant_id, 'Dragon Chicken', 'Starter', 279, 'NON_VEG', true, true, 15 FROM restaurants WHERE name='Asian Bowl Express'
UNION ALL SELECT restaurant_id, 'Fried Rice Bowl', 'Rice Bowl', 219, 'EGG', false, false, 12 FROM restaurants WHERE name='Asian Bowl Express'
UNION ALL SELECT restaurant_id, 'Brownie Sundae', 'Dessert', 149, 'VEG', false, false, 6 FROM restaurants WHERE name='Asian Bowl Express';

-- Chutneys
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Idli', 'Breakfast', 80, 'VEG', true, false, 8 FROM restaurants WHERE name='Chutneys'
UNION ALL SELECT restaurant_id, 'Masala Dosa', 'Breakfast', 140, 'VEG', true, true, 12 FROM restaurants WHERE name='Chutneys'
UNION ALL SELECT restaurant_id, 'Ghee Karam Dosa', 'Breakfast', 160, 'VEG', true, true, 12 FROM restaurants WHERE name='Chutneys'
UNION ALL SELECT restaurant_id, 'Poori Curry', 'Breakfast', 130, 'VEG', false, false, 10 FROM restaurants WHERE name='Chutneys'
UNION ALL SELECT restaurant_id, 'Filter Coffee', 'Beverage', 60, 'VEG', true, false, 5 FROM restaurants WHERE name='Chutneys'
UNION ALL SELECT restaurant_id, 'Mini Tiffin Combo', 'Combo', 199, 'VEG', true, true, 15 FROM restaurants WHERE name='Chutneys';

-- Bawarchi Express
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Chicken Dum Biryani', 'Main Course', 279, 'NON_VEG', true, true, 20 FROM restaurants WHERE name='Bawarchi Express'
UNION ALL SELECT restaurant_id, 'Egg Biryani', 'Main Course', 199, 'EGG', true, false, 15 FROM restaurants WHERE name='Bawarchi Express'
UNION ALL SELECT restaurant_id, 'Veg Biryani', 'Main Course', 189, 'VEG', false, false, 14 FROM restaurants WHERE name='Bawarchi Express'
UNION ALL SELECT restaurant_id, 'Chicken 65', 'Starter', 249, 'NON_VEG', true, true, 15 FROM restaurants WHERE name='Bawarchi Express'
UNION ALL SELECT restaurant_id, 'Mirchi Ka Salan', 'Side', 89, 'VEG', false, false, 5 FROM restaurants WHERE name='Bawarchi Express'
UNION ALL SELECT restaurant_id, 'Qubani Ka Meetha', 'Dessert', 139, 'VEG', true, false, 8 FROM restaurants WHERE name='Bawarchi Express';

-- Punjabi Rasoi
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Chole Bhature', 'Main Course', 199, 'VEG', true, true, 15 FROM restaurants WHERE name='Punjabi Rasoi'
UNION ALL SELECT restaurant_id, 'Dal Makhani', 'Main Course', 249, 'VEG', true, true, 18 FROM restaurants WHERE name='Punjabi Rasoi'
UNION ALL SELECT restaurant_id, 'Amritsari Kulcha', 'Bread', 149, 'VEG', true, false, 12 FROM restaurants WHERE name='Punjabi Rasoi'
UNION ALL SELECT restaurant_id, 'Tandoori Chicken', 'Starter', 349, 'NON_VEG', true, true, 22 FROM restaurants WHERE name='Punjabi Rasoi'
UNION ALL SELECT restaurant_id, 'Lassi', 'Beverage', 99, 'VEG', true, false, 5 FROM restaurants WHERE name='Punjabi Rasoi'
UNION ALL SELECT restaurant_id, 'Rasmalai', 'Dessert', 129, 'VEG', false, false, 6 FROM restaurants WHERE name='Punjabi Rasoi';

-- Cafe Milano
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Margherita Pizza', 'Pizza', 349, 'VEG', true, false, 16 FROM restaurants WHERE name='Cafe Milano'
UNION ALL SELECT restaurant_id, 'Penne Alfredo', 'Pasta', 399, 'VEG', true, true, 18 FROM restaurants WHERE name='Cafe Milano'
UNION ALL SELECT restaurant_id, 'Chicken Lasagna', 'Main Course', 499, 'NON_VEG', true, true, 22 FROM restaurants WHERE name='Cafe Milano'
UNION ALL SELECT restaurant_id, 'Garlic Bread', 'Starter', 179, 'VEG', true, false, 8 FROM restaurants WHERE name='Cafe Milano'
UNION ALL SELECT restaurant_id, 'Tiramisu', 'Dessert', 249, 'VEG', true, true, 8 FROM restaurants WHERE name='Cafe Milano'
UNION ALL SELECT restaurant_id, 'Cold Coffee', 'Beverage', 169, 'VEG', false, false, 6 FROM restaurants WHERE name='Cafe Milano';

-- Sushi Street
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Veg Sushi Roll', 'Sushi', 399, 'VEG', true, false, 18 FROM restaurants WHERE name='Sushi Street'
UNION ALL SELECT restaurant_id, 'Chicken Teriyaki Bowl', 'Rice Bowl', 449, 'NON_VEG', true, true, 20 FROM restaurants WHERE name='Sushi Street'
UNION ALL SELECT restaurant_id, 'Prawn Tempura', 'Starter', 499, 'NON_VEG', true, true, 18 FROM restaurants WHERE name='Sushi Street'
UNION ALL SELECT restaurant_id, 'Miso Soup', 'Soup', 199, 'VEG', false, false, 8 FROM restaurants WHERE name='Sushi Street'
UNION ALL SELECT restaurant_id, 'Ramen Bowl', 'Noodles', 459, 'EGG', true, false, 20 FROM restaurants WHERE name='Sushi Street'
UNION ALL SELECT restaurant_id, 'Mochi Ice Cream', 'Dessert', 249, 'VEG', false, true, 6 FROM restaurants WHERE name='Sushi Street';

-- Pizza Hub
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Farmhouse Pizza', 'Pizza', 399, 'VEG', true, true, 18 FROM restaurants WHERE name='Pizza Hub'
UNION ALL SELECT restaurant_id, 'Chicken Pepperoni Pizza', 'Pizza', 499, 'NON_VEG', true, true, 20 FROM restaurants WHERE name='Pizza Hub'
UNION ALL SELECT restaurant_id, 'Cheese Burst Pizza', 'Pizza', 449, 'VEG', true, false, 18 FROM restaurants WHERE name='Pizza Hub'
UNION ALL SELECT restaurant_id, 'Garlic Breadsticks', 'Starter', 149, 'VEG', true, false, 8 FROM restaurants WHERE name='Pizza Hub'
UNION ALL SELECT restaurant_id, 'Choco Lava Cake', 'Dessert', 119, 'VEG', true, false, 6 FROM restaurants WHERE name='Pizza Hub'
UNION ALL SELECT restaurant_id, 'Mint Mojito', 'Beverage', 99, 'VEG', false, false, 5 FROM restaurants WHERE name='Pizza Hub';

-- Rayalaseema Ruchulu
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Ragi Sangati', 'Main Course', 199, 'VEG', true, true, 15 FROM restaurants WHERE name='Rayalaseema Ruchulu'
UNION ALL SELECT restaurant_id, 'Natu Kodi Curry', 'Main Course', 349, 'NON_VEG', true, true, 25 FROM restaurants WHERE name='Rayalaseema Ruchulu'
UNION ALL SELECT restaurant_id, 'Gongura Chicken', 'Main Course', 329, 'NON_VEG', true, false, 22 FROM restaurants WHERE name='Rayalaseema Ruchulu'
UNION ALL SELECT restaurant_id, 'Ulavacharu Rice', 'Rice', 189, 'VEG', false, false, 12 FROM restaurants WHERE name='Rayalaseema Ruchulu'
UNION ALL SELECT restaurant_id, 'Kodi Vepudu', 'Starter', 289, 'NON_VEG', true, true, 18 FROM restaurants WHERE name='Rayalaseema Ruchulu'
UNION ALL SELECT restaurant_id, 'Payasam', 'Dessert', 99, 'VEG', false, false, 8 FROM restaurants WHERE name='Rayalaseema Ruchulu';

-- Tiffin Box
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Idli Vada Combo', 'Breakfast', 99, 'VEG', true, true, 8 FROM restaurants WHERE name='Tiffin Box'
UNION ALL SELECT restaurant_id, 'Onion Dosa', 'Breakfast', 120, 'VEG', true, false, 10 FROM restaurants WHERE name='Tiffin Box'
UNION ALL SELECT restaurant_id, 'Pesarattu', 'Breakfast', 130, 'VEG', false, true, 12 FROM restaurants WHERE name='Tiffin Box'
UNION ALL SELECT restaurant_id, 'Upma', 'Breakfast', 90, 'VEG', false, false, 8 FROM restaurants WHERE name='Tiffin Box'
UNION ALL SELECT restaurant_id, 'Tea', 'Beverage', 30, 'VEG', true, false, 4 FROM restaurants WHERE name='Tiffin Box'
UNION ALL SELECT restaurant_id, 'Mini Meals', 'Meals', 160, 'VEG', true, true, 14 FROM restaurants WHERE name='Tiffin Box';

-- Grill Nation
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'BBQ Chicken Wings', 'Starter', 349, 'NON_VEG', true, true, 20 FROM restaurants WHERE name='Grill Nation'
UNION ALL SELECT restaurant_id, 'Paneer Grill Skewers', 'Starter', 299, 'VEG', true, false, 18 FROM restaurants WHERE name='Grill Nation'
UNION ALL SELECT restaurant_id, 'Mutton Seekh Kebab', 'Starter', 449, 'NON_VEG', true, true, 22 FROM restaurants WHERE name='Grill Nation'
UNION ALL SELECT restaurant_id, 'Grilled Fish', 'Main Course', 499, 'NON_VEG', true, true, 25 FROM restaurants WHERE name='Grill Nation'
UNION ALL SELECT restaurant_id, 'Veg BBQ Platter', 'Combo', 399, 'VEG', false, false, 20 FROM restaurants WHERE name='Grill Nation'
UNION ALL SELECT restaurant_id, 'Brownie Ice Cream', 'Dessert', 179, 'VEG', true, false, 8 FROM restaurants WHERE name='Grill Nation';

-- Burger Bay
INSERT INTO menu_items (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
SELECT restaurant_id, 'Classic Veg Burger', 'Burger', 149, 'VEG', true, false, 10 FROM restaurants WHERE name='Burger Bay'
UNION ALL SELECT restaurant_id, 'Chicken Cheese Burger', 'Burger', 199, 'NON_VEG', true, true, 12 FROM restaurants WHERE name='Burger Bay'
UNION ALL SELECT restaurant_id, 'Crispy Fries', 'Sides', 99, 'VEG', true, false, 7 FROM restaurants WHERE name='Burger Bay'
UNION ALL SELECT restaurant_id, 'Peri Peri Fries', 'Sides', 129, 'VEG', true, false, 7 FROM restaurants WHERE name='Burger Bay'
UNION ALL SELECT restaurant_id, 'Chocolate Shake', 'Beverage', 159, 'VEG', true, true, 6 FROM restaurants WHERE name='Burger Bay'
UNION ALL SELECT restaurant_id, 'Brownie Sundae', 'Dessert', 169, 'VEG', false, false, 6 FROM restaurants WHERE name='Burger Bay';

SELECT 'Expanded DineSlot demo data inserted successfully' AS message;