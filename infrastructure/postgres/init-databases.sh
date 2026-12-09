#!/bin/bash

set -euo pipefail

echo "Initializing service databases..."

psql -X -v ON_ERROR_STOP=1 \
    --username "$POSTGRES_USER" \
    --dbname "$POSTGRES_DB" \
    --set=driver_password="$DRIVER_DB_PASSWORD" \
    --set=order_password="$ORDER_DB_PASSWORD" \
    --set=auth_password="$AUTH_DB_PASSWORD" <<'SQL'

    CREATE ROLE driver_user LOGIN PASSWORD :'driver_password';
    CREATE ROLE order_user LOGIN PASSWORD :'order_password';
    CREATE ROLE auth_user LOGIN PASSWORD :'auth_password';

    CREATE DATABASE driver_db OWNER driver_user;
    CREATE DATABASE order_db OWNER order_user;
    CREATE DATABASE auth_db OWNER auth_user;

    REVOKE ALL ON DATABASE driver_db FROM PUBLIC;
    REVOKE ALL ON DATABASE order_db FROM PUBLIC;
    REVOKE ALL ON DATABASE auth_db FROM PUBLIC;

    GRANT CONNECT ON DATABASE driver_db TO driver_user;
    GRANT CONNECT ON DATABASE order_db TO order_user;
    GRANT CONNECT ON DATABASE auth_db TO auth_user;

SQL

echo "Service databases initialized successfully."
