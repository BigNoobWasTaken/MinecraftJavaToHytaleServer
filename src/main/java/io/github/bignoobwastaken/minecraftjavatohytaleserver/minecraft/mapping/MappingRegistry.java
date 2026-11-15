package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.mapping;

import io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft.mapping.managers.*;
import lombok.Getter;

@Getter
public class MappingRegistry {
    public static final MappingRegistry INSTANCE = new MappingRegistry();

    private final BlockMapper blockMapper;
    private final FluidMapper fluidMapper;
    private final ItemMapper itemMapper;
    private final EntityMapper entityMapper;
    private final SoundMapper soundMapper;

    {
        this.blockMapper = new BlockMapper();
        this.fluidMapper = new FluidMapper();
        this.itemMapper = new ItemMapper();
        this.entityMapper = new EntityMapper();
        this.soundMapper = new SoundMapper();

        this.blockMapper.loadMappings();
        this.fluidMapper.loadMappings();
        this.itemMapper.loadMappings();
        this.entityMapper.loadMappings();
        this.soundMapper.loadMappings();
    }

    private MappingRegistry() {}
}