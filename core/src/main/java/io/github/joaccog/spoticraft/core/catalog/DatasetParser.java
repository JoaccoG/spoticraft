package io.github.joaccog.spoticraft.core.catalog;

import java.io.Reader;
import java.util.List;

/** Reads the files of the curated dataset (ADR-0007). The file format belongs to {@code infra}. */
public interface DatasetParser {
    /** Reads a {@code composers.json} file. */
    List<Composer> composers(Reader file) throws InvalidDatasetException;

    /** Reads a {@code tags.json} file. */
    List<Tag> tags(Reader file) throws InvalidDatasetException;

    /** Reads one file from {@code albums/}. */
    DatasetAlbum album(Reader file) throws InvalidDatasetException;
}
