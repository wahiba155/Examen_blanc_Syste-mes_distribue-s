#!/bin/bash
set -e
# L'image MySQL a déjà créé orders_app depuis MYSQL_USER / MYSQL_PASSWORD.
mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<'SQL'
CREATE DATABASE IF NOT EXISTS inventory_query;
CREATE DATABASE IF NOT EXISTS order_query;
CREATE DATABASE IF NOT EXISTS order_command;
GRANT ALL PRIVILEGES ON inventory_query.* TO 'orders_app'@'%';
GRANT ALL PRIVILEGES ON order_query.* TO 'orders_app'@'%';
GRANT ALL PRIVILEGES ON order_command.* TO 'orders_app'@'%';
SQL
