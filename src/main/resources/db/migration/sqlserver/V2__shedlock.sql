-- Distributed lock table for @SchedulerLock (ShedLock JDBC provider)
create table shedlock (
    name varchar(64) not null,
    lock_until datetime2 not null,
    locked_at datetime2 not null,
    locked_by varchar(255) not null,
    primary key (name)
);
