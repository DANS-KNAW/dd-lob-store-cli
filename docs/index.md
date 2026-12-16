dd-lob-store-cli
================

Provides the `lob-store` command to interact with the `dd-lob-store` service via its [REST API]{:target=_blank}.

SYNOPSIS
--------

```bash
# Transfers
lob-store add-transfer [--force] --sha1 <sha1> \
    --datastation <datastation> <fileId>
lob-store add-transfer [--force] { -i | --input-file } <path>
lob-store get-transfer <id>
lob-store get-transfer-by-hash [--status <status>] \
    [--datastation <datastation>] <sha1>
lob-store flush-transfers <datastation>

# Locations
lob-store get-location --store <datastation> <sha1>

# Erasures
lob-store erase --datastation <datastation> --reason <text> \
    [--dry-run] [{ -y | --yes }] <sha1>...
lob-store erase --datastation <datastation> --reason <text> \
    [--dry-run] [{ -y | --yes }] --from-file <path>
lob-store list-erasures [--datastation <datastation>] \
    [--status <status>[,<status>...]]
lob-store get-erasure <id>
lob-store retry-erasure <id>
```

For more information on a subcommand use:

```bash
lob-store <subcommand> --help
```

### Input file

The input file of `add-transfer` is a CSV file with a header row and the columns `DATASTATION`, `SHA1` and `FILEID` (the database id of the file in
Dataverse), in any order. The names of the columns are not case-sensitive.

### Erasing files

`erase` erases files from the LOB store of a Data Station. The service does this in the background, in one erase job per bucket: the bucket is
recalled from tape, repacked without the erased files and stored again under the same name; a bucket that holds no other files is deleted. Follow
the jobs with `list-erasures` and `get-erasure`; `list-erasures --status` takes one or more statuses, e.g.
`--status RECALLING,FAILED` for the jobs that wait for a recall or have failed. Erasing must be enabled in the configuration of the service.

Erasing cannot be undone. The content is gone for good, also for other files of the Data Station with the same content (the same SHA-1),
because the LOB store keeps each content only once. Therefore `erase` first shows what will happen (which files are erased from which bucket,
how many files the bucket keeps, and whether it is rewritten or deleted) and then asks for confirmation: type `yes` to continue. Use
`--dry-run` to only see what would happen, and `--yes` to skip the confirmation, e.g. in a script. The request is carried out completely or not
at all: if one of the files is not in the LOB store, has a transfer in progress, is already (being) erased, or is in a bucket with an unfinished
erase job, nothing is erased and the command lists the causes.

The reason given with `--reason` is stored with the erase jobs; use a reference such as a ticket number, and no personal data.

A failed erase job keeps its bucket: no other erase job can be started for that bucket until the failed job is retried with `retry-erasure`
(after the cause is fixed) and done. A job only fails before anything has changed.

### Storing an erased file again

`add-transfer` refuses a file that was erased from the LOB store (`Erased: ...`), and `get-location` reports when it was erased. Use
`add-transfer --force` to store such a file again anyway, for instance when the content was erased by mistake and is still available in the Data
Station.

### Command line completion

`lob-store generate-completion` prints a bash completion script for the CLI. Besides the commands and options, it completes the Data Station
arguments (`--datastation`, `--store` and the argument of `flush-transfers`) with the names in the `datastations` setting of the configuration file
of the user who runs it. These names are only used for completion; other names are still accepted. They are fixed in the script, so after changing
the setting, generate and install the script again, e.g.:

```bash
lob-store generate-completion > /etc/bash_completion.d/lob-store-completion.sh
```

[REST API]: {{ dd_lob_store_api }}
