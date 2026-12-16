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

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HelpTest extends AbstractCommandTest {

    @Test
    void help_should_work_for_all_subcommands() {
        var commands = List.of(new AddTransferCommand(api), new GetTransferCommand(api), new GetTransferByHashCommand(api),
            new FlushTransfersCommand(api),
            new GetLocationCommand(api), new EraseCommand(api), new ListErasuresCommand(api), new GetErasureCommand(api),
            new RetryErasureCommand(api));
        for (var command : commands) {
            assertThat(execute(command, "--help")).as(command.getClass().getSimpleName()).isEqualTo(0);
        }
        // picocli wraps the descriptions
        assertThat(out().replaceAll("\\s+", " ")).contains("Erasing cannot be undone").contains("Must not contain personal data");
    }
}
