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
package nl.knaw.dans.lobstorecli;

import nl.knaw.dans.lobstorecli.config.DdLobStoreCliConfig;
import org.junit.jupiter.api.Test;
import picocli.AutoComplete;
import picocli.CommandLine;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DdLobStoreCliDatastationCompletionTest {

    private static CommandLine commandLineWithDatastations(String... names) {
        var config = new DdLobStoreCliConfig();
        config.setApiUrl(URI.create("http://localhost:20385/"));
        config.setDatastations(List.of(names));
        var cli = new DdLobStoreCli();
        var commandLine = new CommandLine(cli);
        cli.configureCommandLine(commandLine, config);
        return commandLine;
    }

    @Test
    void the_configured_datastations_are_the_completion_candidates_of_the_datastation_arguments() {
        var commandLine = commandLineWithDatastations("ssh", "archaeology");

        for (var command : List.of("add-transfer", "get-transfer-by-hash", "erase", "list-erasures")) {
            var option = commandLine.getSubcommands().get(command).getCommandSpec().findOption("--datastation");
            assertThat(option.completionCandidates()).as(command).containsExactly("archaeology", "ssh");
        }
        assertThat(commandLine.getSubcommands().get("get-location").getCommandSpec().findOption("--store").completionCandidates())
            .containsExactly("archaeology", "ssh");
        assertThat(commandLine.getSubcommands().get("flush-transfers").getCommandSpec().positionalParameters().get(0).completionCandidates())
            .containsExactly("archaeology", "ssh");
    }

    @Test
    void the_generated_completion_script_completes_the_configured_datastations() {
        var commandLine = commandLineWithDatastations("ssh", "archaeology");

        var script = AutoComplete.bash("lob-store", commandLine);

        assertThat(script).contains("datastation_option_args=(\"archaeology\" \"ssh\")");
        assertThat(script).contains("store_option_args=(\"archaeology\" \"ssh\")");
        assertThat(script).contains("datastation_pos_param_args=(\"archaeology\" \"ssh\")");
    }

    @Test
    void a_datastation_that_is_not_configured_is_still_accepted() {
        var commandLine = commandLineWithDatastations("archaeology");

        var result = commandLine.parseArgs("flush-transfers", "unknown");

        assertThat(result.subcommand().commandSpec().positionalParameters().get(0).<String> getValue()).isEqualTo("unknown");
    }
}
