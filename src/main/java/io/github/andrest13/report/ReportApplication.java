package io.github.andrest13.report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.TreeMap;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.PlatformTransactionManager;

@SpringBootApplication
public class ReportApplication {
    public static void main(String[] args) {
        var context = SpringApplication.run(ReportApplication.class, args);
        System.exit(SpringApplication.exit(context));
    }

    @Bean
    Job ticketReport(JobRepository repository, Step summarize) {
        return new JobBuilder("ticketReport", repository).start(summarize).build();
    }

    @Bean
    Step summarize(JobRepository repository, PlatformTransactionManager transactions,
                   @Value("${report.input:samples/tickets.csv}") String input,
                   @Value("${report.output:target/report.csv}") String output) {
        return new StepBuilder("summarize", repository)
            .tasklet((contribution, context) -> {
                writeReport(Path.of(input), Path.of(output));
                return RepeatStatus.FINISHED;
            }, transactions).build();
    }

    static void writeReport(Path source, Path target) throws IOException {
        if (Files.exists(target) && Files.isSameFile(source, target)) {
            throw new IllegalArgumentException("Input and output must be different files");
        }
        var counts = new TreeMap<String, Long>();
        try (var reader = Files.newBufferedReader(source)) {
            if (!"category,priority".equals(reader.readLine())) {
                throw new IllegalArgumentException("Expected header category,priority");
            }
            int line = 1;
            for (String row; (row = reader.readLine()) != null;) {
                line++;
                if (!row.matches("(ACCESS|BILLING|INCIDENT|OTHER),(HIGH|MEDIUM|LOW)")) {
                    throw new IllegalArgumentException("Invalid ticket at line " + line);
                }
                counts.merge(row, 1L, Long::sum);
            }
        }
        Path directory = Files.createDirectories(target.toAbsolutePath().getParent());
        Path tmp = Files.createTempFile(directory, "report-", ".csv");
        try {
            var csv = new StringBuilder("category,priority,count\n");
            counts.forEach((key, count) -> csv.append(key).append(',').append(count).append('\n'));
            Files.writeString(tmp, csv);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
