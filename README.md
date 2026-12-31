# Capital Call Demo

A small API that splits a fund's capital calls between its investors and tracks what they have paid.
See [GLOSSARY.md](GLOSSARY.md) for the terms.

## Run it

```sh
./mvnw spring-boot:run
```

The API is then at `http://localhost:8080`. It needs Java 17.

## Demo data

This data is loaded every time the app starts. It is held in memory, so **anything you create or change
through the API is lost on restart**, and the data below comes back.

### Funds and investors

| Fund | Fund ID | Investor | Investor ID | Commitment |
|---|---|---|---|---|
| Demo Fund I | 1 | Investor A | 1 | $5,000,000.00 |
| Demo Fund I | 1 | Investor B | 2 | $5,000,000.00 |
| Demo Fund I | 1 | Investor C | 3 | $5,000,000.00 |
| Demo Fund II | 10 | Investor D | 101 | $10,000,000.00 |
| Demo Fund II | 10 | Investor E | 102 | $6,000,000.00 |
| Demo Fund II | 10 | Investor F | 103 | $4,000,000.00 |
| Demo Fund III | 20 | Investor G | 201 | $2,500,000.00 |
| Demo Fund III | 20 | Investor H | 202 | $2,500,000.00 |

Demo Fund I has no capital calls. Demo Fund II has two. Demo Fund III has one, which calls
all of its commitments.

### Capital call 1: fully paid

$2,000,000.00 on Demo Fund II, due 60 days before the app started. Nothing is outstanding.

| Investor | Share | Paid | Outstanding |
|---|---|---|---|
| D (101) | 1,000,000.00 | 1,000,000.00 | 0.00 |
| E (102) | 600,000.00 | 600,000.00 | 0.00 |
| F (103) | 400,000.00 | 400,000.00 | 0.00 |

### Capital call 2: partly paid

$1,000,000.01 on Demo Fund II, due 30 days after the app started. It doesn't split evenly, so the
leftover cent goes to Investor D, who has the largest commitment.

| Investor | Share | Paid | Outstanding |
|---|---|---|---|
| D (101) | 500,000.01 | 500,000.01 | 0.00 |
| E (102) | 300,000.00 | 100,000.00 | 200,000.00 |
| F (103) | 200,000.00 | 0.00 | 200,000.00 |

### Capital call 3: past due and unpaid

$5,000,000.00 on Demo Fund III, due 30 days before the app started. Nothing has been paid.

| Investor | Share | Paid | Outstanding |
|---|---|---|---|
| G (201) | 2,500,000.00 | 0.00 | 2,500,000.00 |
| H (202) | 2,500,000.00 | 0.00 | 2,500,000.00 |

## Try it

```sh
# Shares of capital call 2
curl http://localhost:8080/capital-calls/2

# What each investor has paid and still owes
curl http://localhost:8080/capital-calls/2/outstanding

# Record a payment from Investor E
curl -X POST http://localhost:8080/capital-calls/2/payments \
  -H 'Content-Type: application/json' \
  -d '{"investorId": 102, "amount": 50000.00, "reference": "WIRE-1"}'

# Make a new capital call on Demo Fund II
curl -X POST http://localhost:8080/funds/10/capital-calls \
  -H 'Content-Type: application/json' \
  -d '{"amount": 1000000.00, "dueDate": "2099-01-31"}'

# Everything on capital call 3 is outstanding
curl http://localhost:8080/capital-calls/3/outstanding

# Rejected with a 422: Demo Fund III's commitments are fully called, so even 0.01 is too much
curl -i -X POST http://localhost:8080/funds/20/capital-calls \
  -H 'Content-Type: application/json' \
  -d '{"amount": 0.01, "dueDate": "2099-01-31"}'
```
