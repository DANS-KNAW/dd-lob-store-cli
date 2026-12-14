dd-lob-store-cli
================

Provides the `lob-store` command to interact with the `dd-lob-store` service via its [REST API]{:target=_blank}.

SYNOPSIS
--------

```bash
# Transfers
lob-store add-transfer --sha1 <sha1> --datastation <datastation> <fileId>
lob-store add-transfer { -i | --input-file } <path>
lob-store get-transfer <id>
lob-store get-transfer-by-hash [--status <status>] \
    [--datastation <datastation>] <sha1>
lob-store flush-transfers <datastation>

# Locations
lob-store get-location --store <datastation> <sha1>
```

For more information on a subcommand use:

```bash
lob-store <subcommand> --help
```

### Input file

The input file of `add-transfer` is a CSV file with a header row and the columns `DATASTATION`, `SHA1` and `FILEID` (the database id of the file in
Dataverse), in any order. The names of the columns are not case-sensitive.

[REST API]: {{ dd_lob_store_api }}
