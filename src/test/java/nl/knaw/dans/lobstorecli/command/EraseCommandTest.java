/*
 * Copyright (C) 2026 DANS - Data Archiving and Networked Services (info@dans.knaw.nl)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nl.knaw.dans.lobstorecli.command;

import nl.knaw.dans.lobstorecli.api.EraseItemDto;
import nl.knaw.dans.lobstorecli.api.EraseJobDto;
import nl.knaw.dans.lobstorecli.api.EraseJobStatusDto;
import nl.knaw.dans.lobstorecli.api.EraseOutcomeDto;
import nl.knaw.dans.lobstorecli.api.ErasePlanItemDto;
import nl.knaw.dans.lobstorecli.api.EraseRequestDto;
import nl.knaw.dans.lobstorecli.client.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EraseCommandTest extends AbstractCommandTest {
    private static final String SHA1_A = "a".repeat(40);
    private static final String SHA1_B = "b".repeat(40);
    private static final String SHA1_C = "c".repeat(40);

    @BeforeEach
    void setUpPlan() throws Exception {
        when(api.planErasures(any())).thenReturn(List.of(
            new ErasePlanItemDto().bucket("bucket1").erase(List.of(SHA1_A)).keep(List.of(SHA1_B, SHA1_C)).outcome(EraseOutcomeDto.REWRITTEN)));
        when(api.addErasures(any())).thenReturn(List.of(
            new EraseJobDto().id(UUID.randomUUID()).bucket("bucket1").status(EraseJobStatusDto.PENDING)
                .items(List.of(new EraseItemDto().sha1Sum(SHA1_A)))));
    }

    @Test
    void dry_run_should_show_the_plan_without_erasing() throws Exception {
        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", "--reason", "DD-1", "--dry-run", SHA1_A);

        assertThat(exitCode).isEqualTo(0);
        assertThat(out()).contains("Bucket bucket1: erase 1 file(s), keep 2 file(s); the bucket will be rewritten").contains("  erase " + SHA1_A);
        verify(api).planErasures(new EraseRequestDto().datastation("ds1").sha1Sums(List.of(SHA1_A)).reason("DD-1"));
        verify(api, never()).addErasures(any());
    }

    @Test
    void yes_should_erase_without_asking() throws Exception {
        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", "--reason", "DD-1", "--yes", SHA1_A);

        assertThat(exitCode).isEqualTo(0);
        assertThat(out()).contains("created for bucket bucket1 (1 file(s), status PENDING)");
        assertThat(err()).doesNotContain("Type 'yes'");
        verify(api).addErasures(new EraseRequestDto().datastation("ds1").sha1Sums(List.of(SHA1_A)).reason("DD-1"));
    }

    @Test
    void erase_should_ask_for_confirmation_and_erase_after_yes() throws Exception {
        input("yes\n");

        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", "--reason", "DD-1", SHA1_A);

        assertThat(exitCode).isEqualTo(0);
        assertThat(err()).contains("Erase 1 file(s) from 1 bucket(s) of the LOB store of ds1? This cannot be undone.");
        verify(api).addErasures(any());
    }

    @Test
    void erase_should_abort_without_yes() throws Exception {
        input("y\n");

        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", "--reason", "DD-1", SHA1_A);

        assertThat(exitCode).isEqualTo(1);
        assertThat(err()).contains("Aborted; nothing was erased");
        verify(api, never()).addErasures(any());
    }

    @Test
    void from_file_should_read_the_sha1s_and_skip_comments_and_empty_lines() throws Exception {
        var dir = Path.of("target/test/EraseCommandTest");
        Files.createDirectories(dir);
        var file = dir.resolve("sha1s.txt");
        Files.writeString(file, "# files of ticket DD-1\n" + SHA1_A + "\n\n  " + SHA1_B + "  \n");

        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", "--reason", "DD-1", "--dry-run", "--from-file", file.toString());

        assertThat(exitCode).isEqualTo(0);
        verify(api).planErasures(new EraseRequestDto().datastation("ds1").sha1Sums(List.of(SHA1_A, SHA1_B)).reason("DD-1"));
    }

    @Test
    void sha1s_and_from_file_together_should_be_refused() throws Exception {
        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", "--reason", "DD-1", "--from-file", "x.txt", SHA1_A);

        assertThat(exitCode).isEqualTo(2);
        verify(api, never()).planErasures(any());
    }

    @Test
    void reason_should_be_required() throws Exception {
        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", SHA1_A);

        assertThat(exitCode).isEqualTo(2);
        assertThat(err()).contains("--reason");
        verify(api, never()).planErasures(any());
    }

    @Test
    void conflict_should_show_the_causes() throws Exception {
        when(api.planErasures(any())).thenThrow(new ApiException(409, Map.of(),
            "{\"message\":\"Some files cannot be erased now\",\"transfersInProgress\":[\"" + SHA1_A
                + "\"],\"alreadyErased\":[],\"busyBuckets\":[\"bucket2\"]}"));

        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", "--reason", "DD-1", "--yes", SHA1_A);

        assertThat(exitCode).isEqualTo(1);
        assertThat(err())
            .contains("Error (status 409): Some files cannot be erased now")
            .contains("Transfer in progress: " + SHA1_A)
            .contains("Bucket with an unfinished erase job: bucket2")
            .doesNotContain("Erased or being erased");
        verify(api, never()).addErasures(any());
    }

    @Test
    void disabled_erasing_should_show_the_message_of_the_service() throws Exception {
        when(api.planErasures(any())).thenReturn(List.of());
        when(api.addErasures(any())).thenThrow(new ApiException(403, Map.of(),
            "{\"code\":403,\"message\":\"Erasing files is disabled in the configuration of the service\"}"));

        var exitCode = execute(new EraseCommand(api), "--datastation", "ds1", "--reason", "DD-1", "--yes", SHA1_A);

        assertThat(exitCode).isEqualTo(1);
        assertThat(err()).contains("Error (status 403): Erasing files is disabled in the configuration of the service");
    }
}
