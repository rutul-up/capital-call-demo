insert into fund (id, name) values (1, 'Demo Fund I');

insert into investor (id, fund_id, name, commitment) values
    (1, 1, 'Investor A', 5000000.00),
    (2, 1, 'Investor B', 5000000.00),
    (3, 1, 'Investor C', 5000000.00);
