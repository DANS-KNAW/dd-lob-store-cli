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

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class TableTest {

    private static String print(Table table) {
        var bytes = new ByteArrayOutputStream();
        table.print(new PrintStream(bytes, true, StandardCharsets.UTF_8));
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void print_should_align_the_columns_to_the_widest_value() {
        var table = new Table("A", "LONG HEADER", "C");
        table.addRow("long value", "x", "last");
        table.addRow("y", "z", "w");

        assertThat(print(table).lines()).containsExactly(
            "A           LONG HEADER  C",
            "----------  -----------  ----",
            "long value  x            last",
            "y           z            w");
    }

    @Test
    void print_should_show_empty_values_as_a_dash() {
        var table = new Table("A", "B");
        table.addRow(null, "");

        assertThat(print(table).lines()).containsExactly(
            "A  B",
            "-  -",
            "-  -");
    }

    @Test
    void addRow_should_reject_a_row_with_the_wrong_number_of_values() {
        var table = new Table("A", "B");

        assertThatThrownBy(() -> table.addRow("x"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Expected 2 values, got 1");
    }
}
