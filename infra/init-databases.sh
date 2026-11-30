#!/bin/bash
set -euo pipefail

create_db() {
  local db=$1 user=$2 password=$3
  echo "Creating database $db owned by $user"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<-SQL
    CREATE USER $user WITH PASSWORD '$password';
    CREATE DATABASE $db OWNER $user;
    REVOKE ALL ON DATABASE $db FROM PUBLIC;
SQL
}

create_db identity_db "$IDENTITY_DB_USER" "$IDENTITY_DB_PASSWORD"
create_db booking_db  "$BOOKING_DB_USER"  "$BOOKING_DB_PASSWORD"
create_db event_db    "$EVENT_DB_USER"    "$EVENT_DB_PASSWORD"
create_db payment_db  "$PAYMENT_DB_USER"  "$PAYMENT_DB_PASSWORD"
