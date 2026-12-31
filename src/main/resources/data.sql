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
