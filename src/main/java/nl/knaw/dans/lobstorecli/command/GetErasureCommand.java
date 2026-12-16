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
import nl.knaw.dans.lobstorecli.client.ApiException;
import nl.knaw.dans.lobstorecli.client.DefaultApi;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.util.UUID;
import java.util.concurrent.Callable;

@Command(name = "get-erasure", mixinStandardHelpOptions = true, description = "Show an erase job and its files")
@RequiredArgsConstructor
public class GetErasureCommand implements Callable<Integer> {

    @NonNull
    private final DefaultApi api;

    @Parameters(index = "0", paramLabel = "<id>", description = "The ID of the erase job")
    private UUID id;

    @Override
    public Integer call() throws Exception {
        try {
            var job = api.getErasure(id);
            System.out.println("ID: " + job.getId());
            System.out.println("Datastation: " + job.getDatastation());
            System.out.println("Bucket: " + job.getBucket());
            System.out.println("Status: " + job.getStatus());
            if (job.getOutcome() != null) {
                System.out.println("Outcome: " + job.getOutcome());
            }
            System.out.println("Reason: " + job.getReason());
            System.out.println("Created: " + job.getCreated());
            if (job.getFinished() != null) {
                System.out.println("Finished: " + job.getFinished());
            }
            if (job.getMessage() != null) {
                System.out.println("Message: " + job.getMessage());
            }
            System.out.println("Files:");
            if (job.getItems() != null) {
                for (var item : job.getItems()) {
                    System.out.println("  " + item.getSha1Sum() + (item.getErased() != null ? " erased " + item.getErased() : " not erased yet"));
                }
            }
            return 0;
        }
        catch (ApiException e) {
            ApiErrors.print(e);
            return 1;
        }
    }
}
