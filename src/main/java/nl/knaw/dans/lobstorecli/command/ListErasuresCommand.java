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

import java.util.Objects;
import java.util.concurrent.Callable;

@Command(name = "list-erasures", mixinStandardHelpOptions = true, description = "List the erase jobs, newest first, as tab-separated values")
@RequiredArgsConstructor
public class ListErasuresCommand implements Callable<Integer> {

    @NonNull
    private final DefaultApi api;

    @Option(names = { "--datastation" }, description = "Only the jobs of this Data Station")
    private String datastation;

    @Option(names = { "--status" }, description = "Only the jobs with this status: ${COMPLETION-CANDIDATES}")
    private EraseJobStatusDto status;

    @Override
    public Integer call() throws Exception {
        try {
            var jobs = api.getErasures(datastation, status);
            if (jobs.isEmpty()) {
                System.err.println("No erase jobs found");
                return 0;
            }
            System.out.println(String.join("\t", "ID", "DATASTATION", "BUCKET", "STATUS", "OUTCOME", "CREATED", "FINISHED"));
            for (var job : jobs) {
                System.out.println(
                    String.join("\t", String.valueOf(job.getId()), job.getDatastation(), job.getBucket(), String.valueOf(job.getStatus()),
                        Objects.toString(job.getOutcome(), ""), Objects.toString(job.getCreated(), ""), Objects.toString(job.getFinished(), "")));
            }
            return 0;
        }
        catch (ApiException e) {
            ApiErrors.print(e);
            return 1;
        }
    }
}
