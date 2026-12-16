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
import nl.knaw.dans.lobstorecli.api.EraseOutcomeDto;
import nl.knaw.dans.lobstorecli.api.ErasePlanItemDto;
import nl.knaw.dans.lobstorecli.api.EraseRequestDto;
import nl.knaw.dans.lobstorecli.client.ApiException;
import nl.knaw.dans.lobstorecli.client.DefaultApi;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

@Command(name = "erase",
         mixinStandardHelpOptions = true,
         description = {
             "Erase files from the LOB store of a Data Station. Each bucket that holds one of the files is recalled from tape, repacked without the "
                 + "files and stored again under the same name; a bucket that holds no other files is deleted. The service does this in the "
                 + "background, in one erase job per bucket; follow them with get-erasure or list-erasures.",
             "Erasing cannot be undone. The content is gone for good, also for other files of the Data Station with the same content (the same "
                 + "SHA-1), because the LOB store keeps each content only once.",
             "The command first shows what will happen. Without --yes it then asks for confirmation; with --dry-run it stops there." })
@RequiredArgsConstructor
public class EraseCommand implements Callable<Integer> {

    @NonNull
    private final DefaultApi api;

    @Option(names = { "--datastation" },
            description = "Shortname of the Data Station",
            required = true,
            completionCandidates = DatastationCandidates.class)
    private String datastation;

    @Option(names = { "--reason" },
            description = "Why the files are erased, e.g. a ticket number; recorded with the erase jobs. Must not contain personal data.",
            required = true)
    private String reason;

    @Option(names = { "--dry-run" }, description = "Only show what would happen")
    private boolean dryRun;

    @Option(names = { "--yes", "-y" }, description = "Do not ask for confirmation")
    private boolean yes;

    @ArgGroup(multiplicity = "1")
    private FileSelection files;

    private static class FileSelection {
        @Parameters(arity = "1..*", paramLabel = "<sha1>", description = "SHA-1 checksums of the files to erase")
        private List<String> sha1Sums;

        @Option(names = { "--from-file" }, paramLabel = "<path>",
                description = "File with the SHA-1 checksums of the files to erase, one per line; empty lines and lines starting with # are ignored",
                required = true)
        private Path fromFile;
    }

    @Override
    public Integer call() throws Exception {
        var sha1Sums = files.fromFile != null ? readSha1Sums(files.fromFile) : files.sha1Sums;
        if (sha1Sums.isEmpty()) {
            System.err.println("No SHA-1 checksums given");
            return 1;
        }
        var request = new EraseRequestDto().datastation(datastation).sha1Sums(sha1Sums).reason(reason);
        try {
            var plan = api.planErasures(request);
            printPlan(plan);
            if (dryRun) {
                System.err.println("Dry run; nothing was erased");
                return 0;
            }
            if (!yes && !confirm(sha1Sums.size(), plan.size())) {
                System.err.println("Aborted; nothing was erased");
                return 1;
            }
            for (var job : api.addErasures(request)) {
                System.out.printf("Erase job %s created for bucket %s (%d file(s), status %s)%n", job.getId(), job.getBucket(),
                    job.getItems() == null ? 0 : job.getItems().size(), job.getStatus());
            }
            return 0;
        }
        catch (ApiException e) {
            ApiErrors.print(e);
            return 1;
        }
    }

    private static List<String> readSha1Sums(Path file) throws IOException {
        return Files.readAllLines(file, StandardCharsets.UTF_8).stream()
            .map(String::strip)
            .filter(line -> !line.isEmpty() && !line.startsWith("#"))
            .toList();
    }

    private static void printPlan(List<ErasePlanItemDto> plan) {
        for (var item : plan) {
            var outcome = item.getOutcome() == EraseOutcomeDto.DELETED ? "deleted" : "rewritten";
            System.out.printf("Bucket %s: erase %d file(s), keep %d file(s); the bucket will be %s%n", item.getBucket(), item.getErase().size(),
                item.getKeep() == null ? 0 : item.getKeep().size(), outcome);
            for (var sha1Sum : item.getErase()) {
                System.out.println("  erase " + sha1Sum);
            }
        }
    }

    private boolean confirm(int files, int buckets) throws IOException {
        System.err.printf("Erase %d file(s) from %d bucket(s) of the LOB store of %s? This cannot be undone. Type 'yes' to continue: ", files,
            buckets,
            datastation);
        System.err.flush();
        var line = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)).readLine();
        return line != null && line.strip().equals("yes");
    }
}
