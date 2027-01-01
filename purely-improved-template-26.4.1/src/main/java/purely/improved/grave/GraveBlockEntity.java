package purely.improved.grave;

import purely.improved.api.grave.GraveExtensions;
import net.minecraft.resources.Identifier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GraveBlockEntity extends BlockEntity {
	/**
	 * An item and the inventory slot it came from. Slot -1 means it was held by the cursor. A source
	 * is the id of the mod extension it came from, empty for the normal inventory.
	 */
	public record Entry(int slot, ItemStack stack, String source) {
		public Entry(int slot, ItemStack stack) {
			this(slot, stack, "");
		}

		static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("slot").forGetter(Entry::slot),
				ItemStack.CODEC.fieldOf("stack").forGetter(Entry::stack),
				// Graves saved before this field existed load as normal inventory.
				Codec.STRING.optionalFieldOf("source", "").forGetter(Entry::source)
		).apply(instance, Entry::new));
	}

	private String owner = "";
	private String ownerName = "";
	private int experience;
	private final List<Entry> items = new ArrayList<>();

	public GraveBlockEntity(BlockPos pos, BlockState state) {
		super(GraveContent.BLOCK_ENTITY, pos, state);
	}

	public void fill(ServerPlayer player, List<Entry> content, int xp) {
		owner = player.getUUID().toString();
		ownerName = player.getPlainTextName();
		experience = xp;
		items.clear();
		items.addAll(content);
		setChanged();
	}

	public String getOwnerName() {
		return ownerName;
	}

	// Only the owner name is sent to players, never the content of the grave.
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putString("ownerName", ownerName);
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	public boolean isOwner(ServerPlayer player) {
		return owner.equals(player.getUUID().toString());
	}

	public void giveBack(ServerPlayer player) {
		Inventory inventory = player.getInventory();
		List<ItemStack> rest = new ArrayList<>();

		// First every item whose old slot is still free, then the others.
		for (Entry entry : items) {
			if (!entry.source().isEmpty()) continue;

			int slot = entry.slot();

			if (slot >= 0 && slot < inventory.getContainerSize() && inventory.getItem(slot).isEmpty()) {
				inventory.setItem(slot, entry.stack().copy());
			} else {
				rest.add(entry.stack().copy());
			}
		}

		// Items of other mods go back through their extension, or into the inventory if it is gone.
		Map<String, List<ItemStack>> extra = new LinkedHashMap<>();

		for (Entry entry : items) {
			if (!entry.source().isEmpty()) {
				extra.computeIfAbsent(entry.source(), key -> new ArrayList<>()).add(entry.stack().copy());
			}
		}

		extra.forEach((source, stacks) -> {
			GraveExtensions.GraveExtension extension = GraveExtensions.all().get(Identifier.parse(source));
			rest.addAll(extension == null ? stacks : extension.giveBack(player, stacks));
		});

		for (ItemStack stack : rest) {
			if (stack.isEmpty()) continue;

			inventory.add(stack);

			if (!stack.isEmpty()) {
				Block.popResource(player.level(), getBlockPos(), stack);
			}
		}

		player.giveExperiencePoints(experience);
		clear();
	}

	public void dropAll(Level level, BlockPos pos) {
		items.forEach(entry -> Block.popResource(level, pos, entry.stack().copy()));
		clear();
	}

	private void clear() {
		items.clear();
		experience = 0;
		setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("owner", owner);
		output.putString("ownerName", ownerName);
		output.putInt("experience", experience);
		output.store("items", Entry.CODEC.listOf(), items);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		owner = input.getStringOr("owner", "");
		ownerName = input.getStringOr("ownerName", "");
		experience = input.getIntOr("experience", 0);
		items.clear();
		items.addAll(input.read("items", Entry.CODEC.listOf()).orElse(List.of()));
	}
}