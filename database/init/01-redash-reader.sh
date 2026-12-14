#!/bin/bash
set -eu

escaped_password=$(printf '%s' "$REDASH_MYSQL_PASSWORD" | sed "s/'/''/g")

mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE USER IF NOT EXISTS '${REDASH_MYSQL_USER}'@'%' IDENTIFIED BY '${escaped_password}';
GRANT SELECT, SHOW VIEW ON ${MYSQL_DATABASE}.* TO '${REDASH_MYSQL_USER}'@'%';
FLUSH PRIVILEGES;
SQL
