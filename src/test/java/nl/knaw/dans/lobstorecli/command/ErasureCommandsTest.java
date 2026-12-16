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
import nl.knaw.dans.lobstorecli.client.ApiException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ErasureCommandsTest extends AbstractCommandTest {
    private static final UUID ID = UUID.fromString("0f8fad5b-d9cb-469f-a165-70867728950e");
    private static final OffsetDateTime CREATED = OffsetDateTime.parse("2026-12-14T10:00:00+01:00");

    private static EraseJobDto job() {
        return new EraseJobDto().id(ID).datastation("ds1").bucket("bucket1").status(EraseJobStatusDto.DONE).outcome(EraseOutcomeDto.REWRITTEN)
            .reason("DD-1").created(CREATED).finished(CREATED.plusHours(5));
    }

    @Test
    void list_erasures_should_print_the_jobs_as_a_table() throws Exception {
        var running = new EraseJobDto().id(UUID.fromString("1b4e28ba-2fa1-11d2-883f-0016d3cca427")).datastation("archaeology").bucket("bucket2")
            .status(EraseJobStatusDto.RECALLING).created(CREATED);
        when(api.getErasures("ds1", null)).thenReturn(List.of(running, job()));

        var exitCode = execute(new ListErasuresCommand(api), "--datastation", "ds1");

        assertThat(exitCode).isEqualTo(0);
        var created = local(CREATED);
        var finished = local(CREATED.plusHours(5));
        assertThat(out().lines()).containsExactly(
            "ID                                    DATASTATION  BUCKET   STATUS     OUTCOME    CREATED              FINISHED",
            "------------------------------------  -----------  -------  ---------  ---------  -------------------  -------------------",
            "1b4e28ba-2fa1-11d2-883f-0016d3cca427  archaeology  bucket2  RECALLING  -          " + created + "  -",
            ID + "  ds1          bucket1  DONE       REWRITTEN  " + created + "  " + finished);
    }

    @Test
    void list_erasures_should_accept_a_comma_separated_list_and_a_repeated_option() throws Exception {
        var statuses = List.of(EraseJobStatusDto.RECALLING, EraseJobStatusDto.FAILED, EraseJobStatusDto.PENDING);
        when(api.getErasures(null, statuses)).thenReturn(List.of());

        var exitCode = execute(new ListErasuresCommand(api), "--status", "RECALLING,FAILED", "--status", "PENDING");

        assertThat(exitCode).isEqualTo(0);
        verify(api).getErasures(null, statuses);
    }

    private static String local(OffsetDateTime time) {
        return time.atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    @Test
    void list_erasures_should_refuse_an_unknown_status() {
        assertThat(execute(new ListErasuresCommand(api), "--status", "BUSY")).isEqualTo(2);
    }

    @Test
    void get_erasure_should_print_the_job_and_its_files() throws Exception {
        when(api.getErasure(ID)).thenReturn(job().items(List.of(
            new EraseItemDto().sha1Sum("a".repeat(40)).erased(CREATED.plusHours(5)),
            new EraseItemDto().sha1Sum("b".repeat(40)))));

        var exitCode = execute(new GetErasureCommand(api), ID.toString());

        assertThat(exitCode).isEqualTo(0);
        assertThat(out())
            .contains("Status: DONE")
            .contains("Outcome: REWRITTEN")
            .contains("Reason: DD-1")
            .contains("  " + "a".repeat(40) + " erased " + CREATED.plusHours(5))
            .contains("  " + "b".repeat(40) + " not erased yet")
            .doesNotContain("Message:");
    }

    @Test
    void get_erasure_should_report_an_unknown_job() throws Exception {
        when(api.getErasure(ID)).thenThrow(new ApiException(404, Map.of(), "{\"code\":404,\"message\":\"Erase job not found: " + ID + "\"}"));

        assertThat(execute(new GetErasureCommand(api), ID.toString())).isEqualTo(1);
        assertThat(err()).contains("Error (status 404): Erase job not found: " + ID);
    }

    @Test
    void retry_erasure_should_retry_the_job() throws Exception {
        when(api.retryErasure(ID)).thenReturn(job().status(EraseJobStatusDto.PENDING));

        assertThat(execute(new RetryErasureCommand(api), ID.toString())).isEqualTo(0);
        verify(api).retryErasure(ID);
        assertThat(out()).contains("Erase job " + ID + " will be retried; status: PENDING");
    }

    @Test
    void retry_erasure_should_report_a_job_that_has_not_failed() throws Exception {
        when(api.retryErasure(ID)).thenThrow(new ApiException(409, Map.of(), "{\"code\":409,\"message\":\"Erase job " + ID + " has not failed\"}"));

        assertThat(execute(new RetryErasureCommand(api), ID.toString())).isEqualTo(1);
        assertThat(err()).contains("Error (status 409): Erase job " + ID + " has not failed");
    }
}
