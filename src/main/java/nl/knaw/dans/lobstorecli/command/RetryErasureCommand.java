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

@Command(name = "retry-erasure",
         mixinStandardHelpOptions = true,
         description =
             "Retry a FAILED erase job from the beginning, after the cause of the failure has been fixed. A failed job keeps its bucket: no "
                 + "other erase job can be started for the bucket until this one is done.")
@RequiredArgsConstructor
public class RetryErasureCommand implements Callable<Integer> {

    @NonNull
    private final DefaultApi api;

    @Parameters(index = "0", paramLabel = "<id>", description = "The ID of the erase job")
    private UUID id;

    @Override
    public Integer call() throws Exception {
        try {
            var job = api.retryErasure(id);
            System.out.println("Erase job " + job.getId() + " will be retried; status: " + job.getStatus());
            return 0;
        }
        catch (ApiException e) {
            ApiErrors.print(e);
            return 1;
        }
    }
}
