# Spring Batch · Ticket report

Count classified support tickets by category and priority using a Spring Batch tasklet. The included CSV contains five fictional tickets. H2 stores job metadata in memory for each process.

## Run from the project root

Use Java 21 and Maven 3.9+.

```sh
mvn clean verify
java -jar target/spring-batch-ticket-report-1.0.0.jar
cat target/report.csv
```

Expected result

```csv
category,priority,count
ACCESS,HIGH,2
BILLING,LOW,1
INCIDENT,HIGH,1
OTHER,MEDIUM,1
```

Override the paths with `--report.input=samples/tickets.csv --report.output=target/summary.csv`. Use separate files. The job replaces a previous report only after validating every row and requires atomic moves in the output directory.

## Input contract

The first line must be `category,priority`. Subsequent lines must contain two unquoted uppercase codes separated by a comma. Accepted categories are ACCESS, BILLING, INCIDENT and OTHER. Priorities are HIGH, MEDIUM and LOW. One row represents one ticket. The job reads one row at a time and maintains at most twelve counters.

The codes match [Spring AI ticket triage](https://github.com/AndresT13/spring-ai-ticket-triage). This example uses a local file and makes no network calls during the job.
