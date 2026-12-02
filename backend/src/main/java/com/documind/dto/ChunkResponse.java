package com.documind.dto;

import com.documind.domain.Chunk;

public record ChunkResponse(Long id, int sequence, Integer page, Integer paragraph, String text) {

    public static ChunkResponse from(Chunk chunk) {
        return new ChunkResponse(chunk.getId(), chunk.getSequence(), chunk.getPage(), chunk.getParagraph(),
                chunk.getText());
    }
}
