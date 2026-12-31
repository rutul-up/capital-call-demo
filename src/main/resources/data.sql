insert into fund (id, name) values (1, 'Demo Fund I');

insert into investor (id, fund_id, name, commitment) values
    (1, 1, 'Investor A', 5000000.00),
    (2, 1, 'Investor B', 5000000.00),
    (3, 1, 'Investor C', 5000000.00);

insert into fund (id, name) values (10, 'Demo Fund II');

insert into investor (id, fund_id, name, commitment) values
    (101, 10, 'Investor D', 10000000.00),
    (102, 10, 'Investor E', 6000000.00),
    (103, 10, 'Investor F', 4000000.00);

-- The database assigns call, share and payment IDs, so they can't clash with records created later.
-- Due dates count from the New York business day on startup, matching CapitalCallValidator.
-- They are cast through text because H2 converts back to the server's time zone when casting straight to a date.
-- Shares and payments find their call by its amount, which is unique within Demo Fund II.
insert into capital_call (fund_id, amount, due_date) values
    (10, 2000000.00, cast(cast(current_timestamp at time zone 'America/New_York' as varchar(10)) as date) - 60),
    (10, 1000000.01, cast(cast(current_timestamp at time zone 'America/New_York' as varchar(10)) as date) + 30);

insert into capital_call_share (capital_call_id, investor_id, amount)
select c.id, s.investor_id, s.amount
from capital_call c
join (values
    (2000000.00, 101, 1000000.00),
    (2000000.00, 102, 600000.00),
    (2000000.00, 103, 400000.00),
    (1000000.01, 101, 500000.01),
    (1000000.01, 102, 300000.00),
    (1000000.01, 103, 200000.00)
) s (call_amount, investor_id, amount) on s.call_amount = c.amount
where c.fund_id = 10;

insert into payment (capital_call_id, investor_id, amount, reference)
select c.id, p.investor_id, p.amount, p.reference
from capital_call c
join (values
    (2000000.00, 101, 1000000.00, 'DEMO-1-D'),
    (2000000.00, 102, 600000.00, 'DEMO-1-E'),
    (2000000.00, 103, 400000.00, 'DEMO-1-F'),
    (1000000.01, 101, 500000.01, 'DEMO-2-D'),
    (1000000.01, 102, 100000.00, 'DEMO-2-E')
) p (call_amount, investor_id, amount, reference) on p.call_amount = c.amount
where c.fund_id = 10;

insert into fund (id, name) values (20, 'Demo Fund III');

insert into investor (id, fund_id, name, commitment) values
    (201, 20, 'Investor G', 2500000.00),
    (202, 20, 'Investor H', 2500000.00);

-- Loaded after Demo Fund II's calls, so the database assigns this one ID 3.
insert into capital_call (fund_id, amount, due_date) values
    (20, 5000000.00, cast(cast(current_timestamp at time zone 'America/New_York' as varchar(10)) as date) - 30);

insert into capital_call_share (capital_call_id, investor_id, amount)
select c.id, s.investor_id, s.amount
from capital_call c
cross join (values
    (201, 2500000.00),
    (202, 2500000.00)
) s (investor_id, amount)
where c.fund_id = 20;
