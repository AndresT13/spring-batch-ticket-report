package io.github.andrest13.report;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"spring.batch.job.enabled=false", "report.output=target/test-report.csv"})
class ReportTest {
    @Test void runsRealJob(@Autowired JobLauncher launcher, @Autowired Job job) throws Exception {
        var execution = launcher.run(job, new JobParameters());
        assertEquals(BatchStatus.COMPLETED, execution.getStatus());
        assertEquals("""
            category,priority,count
            ACCESS,HIGH,2
            BILLING,LOW,1
            INCIDENT,HIGH,1
            OTHER,MEDIUM,1
            """, Files.readString(Path.of("target/test-report.csv")));
    }

    @Test void invalidRowDoesNotOverwriteReport(@TempDir Path dir) throws Exception {
        var input = Files.writeString(dir.resolve("in.csv"), "category,priority\nOTHER,URGENT\n");
        var output = Files.writeString(dir.resolve("out.csv"), "previous");
        assertThrows(IllegalArgumentException.class, () -> ReportApplication.writeReport(input, output));
        assertEquals("previous", Files.readString(output));
    }

    @Test void protectsSource(@TempDir Path dir) throws Exception {
        var input = Files.writeString(dir.resolve("in.csv"), "category,priority\n");
        assertThrows(IllegalArgumentException.class, () -> ReportApplication.writeReport(input, input));
    }
}
