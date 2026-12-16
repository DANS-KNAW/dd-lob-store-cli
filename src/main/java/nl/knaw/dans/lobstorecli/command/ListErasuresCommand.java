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

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import nl.knaw.dans.lobstorecli.api.EraseJobStatusDto;
import nl.knaw.dans.lobstorecli.client.ApiException;
import nl.knaw.dans.lobstorecli.client.DefaultApi;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;

@Command(name = "list-erasures", mixinStandardHelpOptions = true, description = "List the erase jobs, newest first, as a table. The times are in the local time zone; empty values are shown as -.")
@RequiredArgsConstructor
public class ListErasuresCommand implements Callable<Integer> {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @NonNull
    private final DefaultApi api;

    @Option(names = { "--datastation" }, description = "Only the jobs of this Data Station", completionCandidates = DatastationCandidates.class)
    private String datastation;

    @Option(names = { "--status" }, split = ",", paramLabel = "<status>",
            description = "Only the jobs with one of these statuses: ${COMPLETION-CANDIDATES}. Give a comma-separated list or repeat the option.")
    private List<EraseJobStatusDto> statuses;

    @Override
    public Integer call() throws Exception {
        try {
            var jobs = api.getErasures(datastation, statuses);
            if (jobs.isEmpty()) {
                System.err.println("No erase jobs found");
                return 0;
            }
            var table = new Table("ID", "DATASTATION", "BUCKET", "STATUS", "OUTCOME", "CREATED", "FINISHED");
            for (var job : jobs) {
                table.addRow(String.valueOf(job.getId()), job.getDatastation(), job.getBucket(), String.valueOf(job.getStatus()),
                    job.getOutcome() == null ? null : job.getOutcome().toString(), format(job.getCreated()), format(job.getFinished()));
            }
            table.print(System.out);
            return 0;
        }
        catch (ApiException e) {
            ApiErrors.print(e);
            return 1;
        }
    }

    private static String format(OffsetDateTime time) {
        return time == null ? null : time.atZoneSameInstant(ZoneId.systemDefault()).format(TIME_FORMAT);
    }
}
