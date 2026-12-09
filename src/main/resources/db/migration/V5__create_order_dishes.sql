CREATE TABLE order_dishes (
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    dish_id BIGINT NOT NULL REFERENCES dishes(id) ON DELETE CASCADE,
    PRIMARY KEY (order_id, dish_id)
);

CREATE INDEX order_dishes_dish_idx ON order_dishes(dish_id);
