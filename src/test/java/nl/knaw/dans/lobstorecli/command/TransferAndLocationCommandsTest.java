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

import nl.knaw.dans.lobstorecli.api.TransferRequestDto;
import nl.knaw.dans.lobstorecli.api.TransferResponseItemDto;
import nl.knaw.dans.lobstorecli.client.ApiException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransferAndLocationCommandsTest extends AbstractCommandTest {
    private static final String SHA1 = "a".repeat(40);

    @Test
    void add_transfer_should_report_an_erased_file() throws Exception {
        when(api.addTransfers(any())).thenReturn(
            List.of(new TransferResponseItemDto().status(410).message("The file was erased from the LOB store")));

        assertThat(execute(new AddTransferCommand(api), "--sha1", SHA1, "--datastation", "ds1", "123")).isEqualTo(0);
        assertThat(out()).contains("Erased: The file was erased from the LOB store");
        verify(api).addTransfers(List.of(new TransferRequestDto().sha1Sum(SHA1).datastation("ds1").dataverseFileId(123L).force(false)));
    }

    @Test
    void add_transfer_with_force_should_set_force() throws Exception {
        when(api.addTransfers(any())).thenReturn(List.of(new TransferResponseItemDto().status(201)));

        assertThat(execute(new AddTransferCommand(api), "--force", "--sha1", SHA1, "--datastation", "ds1", "123")).isEqualTo(0);
        verify(api).addTransfers(List.of(new TransferRequestDto().sha1Sum(SHA1).datastation("ds1").dataverseFileId(123L).force(true)));
    }

    @Test
    void get_location_should_report_an_erased_file() throws Exception {
        when(api.getLocationByHash("ds1", SHA1)).thenThrow(new ApiException(410, Map.of(),
            "{\"sha1Sum\":\"" + SHA1
                + "\",\"datastation\":\"ds1\",\"jobId\":\"0f8fad5b-d9cb-469f-a165-70867728950e\",\"erased\":\"2026-12-14T15:00:00+01:00\"}"));

        assertThat(execute(new GetLocationCommand(api), "--store", "ds1", SHA1)).isEqualTo(1);
        assertThat(err()).contains(
            "The file was erased from the LOB store of ds1 on 2026-12-14T15:00:00+01:00 (erase job 0f8fad5b-d9cb-469f-a165-70867728950e)");
    }
}
