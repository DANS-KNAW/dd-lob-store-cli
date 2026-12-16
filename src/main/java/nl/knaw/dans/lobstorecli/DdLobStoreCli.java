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

import lombok.extern.slf4j.Slf4j;
import nl.knaw.dans.lib.util.AbstractCommandLineApp;
import nl.knaw.dans.lib.util.ClientProxyBuilder;
import nl.knaw.dans.lib.util.PicocliVersionProvider;
import nl.knaw.dans.lobstorecli.client.ApiClient;
import nl.knaw.dans.lobstorecli.client.DefaultApi;
import nl.knaw.dans.lobstorecli.command.AddTransferCommand;
import nl.knaw.dans.lobstorecli.command.DatastationCandidates;
import nl.knaw.dans.lobstorecli.command.EraseCommand;
import nl.knaw.dans.lobstorecli.command.FlushTransfersCommand;
import nl.knaw.dans.lobstorecli.command.GetErasureCommand;
import nl.knaw.dans.lobstorecli.command.GetLocationCommand;
import nl.knaw.dans.lobstorecli.command.GetTransferByHashCommand;
import nl.knaw.dans.lobstorecli.command.GetTransferCommand;
import nl.knaw.dans.lobstorecli.command.ListErasuresCommand;
import nl.knaw.dans.lobstorecli.command.RetryErasureCommand;
import nl.knaw.dans.lobstorecli.config.DdLobStoreCliConfig;
import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(name = "lob-store",
         mixinStandardHelpOptions = true,
         versionProvider = PicocliVersionProvider.class,
         description = "CLI for dd-lob-store")
@Slf4j
public class DdLobStoreCli extends AbstractCommandLineApp<DdLobStoreCliConfig> {
    public static void main(String[] args) throws Exception {
        new DdLobStoreCli().run(args);
    }

    public String getName() {
        return "CLI for dd-lob-store";
    }

    @Override
    public void configureCommandLine(CommandLine commandLine, DdLobStoreCliConfig config) {
        log.debug("Configuring command line");
        DatastationCandidates.setDatastations(config.getDatastations());
        DefaultApi api = new ClientProxyBuilder<ApiClient, DefaultApi>()
            .apiClientCtor(ApiClient::new)
            .proxyCtor(DefaultApi::new)
            .httpClient(config.getHttpClient())
            .basePath(config.getApiUrl())
            .build();

        commandLine.addSubcommand(new AddTransferCommand(api));
        commandLine.addSubcommand(new GetTransferCommand(api));
        commandLine.addSubcommand(new GetTransferByHashCommand(api));
        commandLine.addSubcommand(new GetLocationCommand(api));
        commandLine.addSubcommand(new FlushTransfersCommand(api));
        commandLine.addSubcommand(new EraseCommand(api));
        commandLine.addSubcommand(new ListErasuresCommand(api));
        commandLine.addSubcommand(new GetErasureCommand(api));
        commandLine.addSubcommand(new RetryErasureCommand(api));
    }
}
