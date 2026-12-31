package com.justgoatthings.mixin;

import com.justgoatthings.GoatHealing;
import com.justgoatthings.boots.BootsPowderSnow;
import com.justgoatthings.boots.GoatBoots;
import com.justgoatthings.boots.GoatBootsAccess;
import com.justgoatthings.boots.GoatBootsData;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.climb.GoatClimbAccess;
import com.justgoatthings.climb.GoatClimbData;
import com.justgoatthings.curse.GoatCurse;
import com.justgoatthings.curse.GoatOutcastHunt;
import com.justgoatthings.curse.GoatOutcastHuntAccess;
import com.justgoatthings.curse.GoatOutcastHuntData;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageAccess;
import com.justgoatthings.forage.GoatForageData;
import com.justgoatthings.fur.GoatShearing;
import com.justgoatthings.fur.GoatShearingAccess;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.herd.GoatHerdAccess;
import com.justgoatthings.herd.GoatHerdData;
import com.justgoatthings.horn.GoatHornAccess;
import com.justgoatthings.horn.GoatHornCaps;
import com.justgoatthings.horn.GoatHornCapsAccess;
import com.justgoatthings.horn.GoatHornCapsData;
import com.justgoatthings.horn.GoatHorns;
import com.justgoatthings.patience.GoatPatience;
import com.justgoatthings.patience.GoatPatienceAccess;
import com.justgoatthings.patience.GoatPatienceData;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.riding.GoatRiding;
import com.justgoatthings.riding.GoatRidingAccess;
import com.justgoatthings.riding.GoatRidingData;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.startle.GoatStartleAccess;
import com.justgoatthings.startle.GoatStartleData;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingAccess;
import com.justgoatthings.taming.GoatTamingData;
import com.justgoatthings.taming.WildGoatLeash;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Goat.class)
public abstract class GoatMixin implements GoatTamingAccess, GoatForageAccess, GoatClimbAccess, GoatPatienceAccess, GoatHerdAccess, GoatStartleAccess, GoatShearingAccess, GoatHornAccess, GoatHornCapsAccess, GoatOutcastHuntAccess, GoatRidingAccess, GoatBootsAccess, PlayerRideableJumping, HasCustomInventoryScreen {
	@Shadow
	@Final
	private static EntityDataAccessor<Boolean> DATA_HAS_LEFT_HORN;

	@Shadow
	@Final
	private static EntityDataAccessor<Boolean> DATA_HAS_RIGHT_HORN;

	@Unique
	private static final EntityDataAccessor<Boolean> jgt$SHEARED = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.BOOLEAN);

	@Unique
	private static final EntityDataAccessor<Boolean> jgt$SADDLED = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.BOOLEAN);

	@Unique
	private static final EntityDataAccessor<Integer> jgt$RIDE_RAM_TICKS = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.INT);

	@Unique
	private static final EntityDataAccessor<ItemStack> jgt$BOOTS = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.ITEM_STACK);

	@Unique
	private static final EntityDataAccessor<Integer> jgt$LEFT_HORN_SHARPNESS = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.INT);

	@Unique
	private static final EntityDataAccessor<Integer> jgt$RIGHT_HORN_SHARPNESS = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.INT);

	@Unique
	private static final EntityDataAccessor<Boolean> jgt$HORN_CAPPED = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.BOOLEAN);

	@Unique
	private boolean jgt$leftHornInstalled;

	@Unique
	private boolean jgt$rightHornInstalled;

	@Shadow
	protected abstract void playEatingSound();

	@Unique
	private GoatTamingData jgt$tamingData;

	@Unique
	private GoatForageData jgt$forageData;

	@Unique
	private GoatClimbData jgt$climbData;

	@Unique
	private GoatPatienceData jgt$patienceData;

	@Unique
	private GoatHerdData jgt$herdData;

	@Unique
	private GoatStartleData jgt$startleData;

	@Unique
	private GoatOutcastHuntData jgt$outcastHuntData;

	@Unique
	private GoatRidingData jgt$ridingData;

	@Unique
	private GoatBootsData jgt$bootsData;

	@Unique
	private GoatHornCapsData jgt$hornCapsData;

	@Override
	public GoatTamingData jgt$getTamingData() {
		if (this.jgt$tamingData == null) {
			this.jgt$tamingData = new GoatTamingData();
		}

		return this.jgt$tamingData;
	}

	@Override
	public GoatForageData jgt$getForageData() {
		if (this.jgt$forageData == null) {
			this.jgt$forageData = new GoatForageData();
		}

		return this.jgt$forageData;
	}

	@Override
	public GoatClimbData jgt$getClimbData() {
		if (this.jgt$climbData == null) {
			this.jgt$climbData = new GoatClimbData();
		}

		return this.jgt$climbData;
	}

	@Override
	public GoatPatienceData jgt$getPatienceData() {
		if (this.jgt$patienceData == null) {
			this.jgt$patienceData = new GoatPatienceData();
		}

		return this.jgt$patienceData;
	}

	@Override
	public GoatHerdData jgt$getHerdData() {
		if (this.jgt$herdData == null) {
			this.jgt$herdData = new GoatHerdData();
		}

		return this.jgt$herdData;
	}

	@Override
	public GoatStartleData jgt$getStartleData() {
		if (this.jgt$startleData == null) {
			this.jgt$startleData = new GoatStartleData();
		}

		return this.jgt$startleData;
	}

	@Override
	public GoatOutcastHuntData jgt$getOutcastHuntData() {
		if (this.jgt$outcastHuntData == null) {
			this.jgt$outcastHuntData = new GoatOutcastHuntData();
		}

		return this.jgt$outcastHuntData;
	}

	@Override
	public GoatRidingData jgt$getRidingData() {
		if (this.jgt$ridingData == null) {
			this.jgt$ridingData = new GoatRidingData();
		}

		return this.jgt$ridingData;
	}

	@Override
	public GoatBootsData jgt$getBootsData() {
		if (this.jgt$bootsData == null) {
			this.jgt$bootsData = new GoatBootsData();
		}

		return this.jgt$bootsData;
	}

	@Override
	public GoatHornCapsData jgt$getHornCapsData() {
		if (this.jgt$hornCapsData == null) {
			this.jgt$hornCapsData = new GoatHornCapsData();
		}

		return this.jgt$hornCapsData;
	}

	@Override
	public boolean jgt$isHornCapped() {
		return ((Goat)(Object)this).getEntityData().get(jgt$HORN_CAPPED);
	}

	@Override
	public void jgt$setHornCapped(boolean capped) {
		((Goat)(Object)this).getEntityData().set(jgt$HORN_CAPPED, capped);
	}

	@Override
	public ItemStack jgt$getSyncedBoots() {
		return ((Goat)(Object)this).getEntityData().get(jgt$BOOTS);
	}

	@Override
	public void jgt$setSyncedBoots(ItemStack stack) {
		((Goat)(Object)this).getEntityData().set(jgt$BOOTS, stack == null ? ItemStack.EMPTY : stack);
	}

	@Override
	public boolean jgt$isSaddled() {
		return ((Goat)(Object)this).getEntityData().get(jgt$SADDLED);
	}

	@Override
	public void jgt$setSaddled(boolean saddled) {
		((Goat)(Object)this).getEntityData().set(jgt$SADDLED, saddled);
	}

	@Override
	public int jgt$getRideRamTicks() {
		return ((Goat)(Object)this).getEntityData().get(jgt$RIDE_RAM_TICKS);
	}

	@Override
	public void jgt$setRideRamTicks(int ramTicks) {
		((Goat)(Object)this).getEntityData().set(jgt$RIDE_RAM_TICKS, ramTicks);
	}

	@Override
	public boolean jgt$isSheared() {
		return ((Goat)(Object)this).getEntityData().get(jgt$SHEARED);
	}

	@Override
	public void jgt$setSheared(boolean sheared) {
		((Goat)(Object)this).getEntityData().set(jgt$SHEARED, sheared);
	}

	@Override
	public void jgt$setLeftHorn(boolean present) {
		((Goat)(Object)this).getEntityData().set(DATA_HAS_LEFT_HORN, present);
	}

	@Override
	public void jgt$setRightHorn(boolean present) {
		((Goat)(Object)this).getEntityData().set(DATA_HAS_RIGHT_HORN, present);
	}

	@Override
	public int jgt$getLeftHornSharpness() {
		return ((Goat)(Object)this).getEntityData().get(jgt$LEFT_HORN_SHARPNESS);
	}

	@Override
	public void jgt$setLeftHornSharpness(int sharpness) {
		((Goat)(Object)this).getEntityData().set(jgt$LEFT_HORN_SHARPNESS, sharpness);
	}

	@Override
	public int jgt$getRightHornSharpness() {
		return ((Goat)(Object)this).getEntityData().get(jgt$RIGHT_HORN_SHARPNESS);
	}

	@Override
	public void jgt$setRightHornSharpness(int sharpness) {
		((Goat)(Object)this).getEntityData().set(jgt$RIGHT_HORN_SHARPNESS, sharpness);
	}

	@Override
	public boolean jgt$isLeftHornInstalled() {
		return this.jgt$leftHornInstalled;
	}

	@Override
	public void jgt$setLeftHornInstalled(boolean installed) {
		this.jgt$leftHornInstalled = installed;
	}

	@Override
	public boolean jgt$isRightHornInstalled() {
		return this.jgt$rightHornInstalled;
	}

	@Override
	public void jgt$setRightHornInstalled(boolean installed) {
		this.jgt$rightHornInstalled = installed;
	}

	@Inject(method = "isFood", at = @At("HEAD"), cancellable = true)
	private void jgt$removeWheatFood(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(false);
	}

	/**
	 * While lying on a wall the goat keeps its normal horizontal width but uses that width as its height. This is the
	 * cross-section of the standing goat: no scale factor is applied, so it fits through a one-block-high opening
	 * without the tiny long-jump hitbox.
	 */
	@Inject(method = "getDefaultDimensions", at = @At("RETURN"), cancellable = true)
	private void jgt$climbDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
		if (pose == GoatClimb.CLIMB_POSE) {
			EntityDimensions base = cir.getReturnValue();

			if (base.height() > 0.0F) {
				cir.setReturnValue(base.scale(1.0F, base.width() / base.height()));
			}
		}
	}

	@Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
	private void jgt$mobInteract(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		Goat goat = (Goat)(Object)this;
		ItemStack stack = player.getItemInHand(hand);

		// Horn caps: wild goats have no inventory, so caps are put on with a right-click. Tamed goats use the inventory
		// slot or Shift+right-click with the caps item; a plain right-click with the item returns PASS there.
		if (stack.is(ModItems.GOAT_HORN_CAPS)) {
			if (goat.level() instanceof ServerLevel serverLevel) {
				cir.setReturnValue(GoatHornCaps.equipOnGoat(serverLevel, goat, player, stack));
			} else {
				cir.setReturnValue(InteractionResult.CONSUME);
			}

			return;
		}

		// Horn shears: cut a horn from the owner's tamed adult goat. Wild goats and other players' goats are denied
		// and use the same ram-and-flee reaction as shearing/hitting a wild goat.
		if (stack.is(ModItems.HORN_SHEARS)) {
			if (goat.level() instanceof ServerLevel serverLevel) {
				cir.setReturnValue(GoatHorns.useHornShears(serverLevel, goat, player, stack, hand));
			} else {
				cir.setReturnValue(InteractionResult.CONSUME);
			}

			return;
		}

		// Goat fur: shearing works on wild and tamed adult goats, exactly like sheep. Repeated attempts do nothing
		// until the fur grows back.
		if (stack.is(Items.SHEARS)) {
			if (goat.level() instanceof ServerLevel serverLevel && GoatShearing.readyForShearing(goat)) {
				GoatShearing.shear(serverLevel, goat, player, stack);
				stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
				goat.gameEvent(GameEvent.SHEAR, player);
				cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
			} else {
				cir.setReturnValue(InteractionResult.CONSUME);
			}

			return;
		}

		// Goat inventory: shift-use with an empty hand opens the saddle slot and the goat preview, like a horse.
		if (stack.isEmpty() && player.isSecondaryUseActive() && GoatRiding.canOpenInventory(goat, player)) {
			if (goat.level() instanceof ServerLevel) {
				GoatRiding.openInventory(goat, player);
			}

			cir.setReturnValue(InteractionResult.SUCCESS);
			return;
		}

		// Riding: a mod saddle goes on a tamed adult goat owned by the player. Mounting uses an empty hand or the
		// salt on a stick itself, so the rider is ready to steer right away.
		if (stack.is(ModItems.GOAT_SADDLE)) {
			if (GoatRiding.canSaddle(goat, player)) {
				if (goat.level() instanceof ServerLevel serverLevel) {
					GoatRiding.saddle(serverLevel, goat, player, stack);
				}

				cir.setReturnValue(InteractionResult.SUCCESS);
			}

			return;
		}

		// Stage 2: salted wheat only feeds tamed goats. isFood stays false so it never tempts
		// and never stops the vanilla ram. This check must run before mounting: the same click on a saddled goat
		// must feed it (or do nothing) and never put the player on its back. A wheat stack in the other hand is
		// treated as the feeding stack when the interacting hand is empty, so feeding from the off hand works too.
		ItemStack feedStack = stack.is(ModItems.SALTED_WHEAT)
			? stack
			: (stack.isEmpty() && !player.isSecondaryUseActive()
				? (hand == InteractionHand.MAIN_HAND ? player.getOffhandItem() : player.getMainHandItem())
				: ItemStack.EMPTY);

		if (feedStack.is(ModItems.SALTED_WHEAT) && GoatTaming.isTamed(goat)) {
			if (goat.isBaby()) {
				if (goat.level() instanceof ServerLevel serverLevel) {
					feedStack.consume(1, player);
					goat.ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(-goat.getAge()), true);
					this.playEatingSound();
					GoatHealing.heal(serverLevel, goat, "salted_wheat");
				}

				cir.setReturnValue(InteractionResult.SUCCESS);
				return;
			}

			boolean leavePush = GoatTaming.data(goat).isFollowPush();

			if (goat.canFallInLove()) {
				if (player instanceof ServerPlayer serverPlayer && goat.level() instanceof ServerLevel serverLevel) {
					feedStack.consume(1, player);
					goat.setInLove(serverPlayer);
					this.playEatingSound();
					GoatHealing.heal(serverLevel, goat, "salted_wheat");

					if (leavePush) {
						GoatTaming.leaveFollowPushAfterFeeding(serverLevel, goat);
					}
				}

				cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
				return;
			}

			// A tamed goat can also be fed salted wheat just to heal, like feeding a dog steak.
			if (goat.getHealth() < goat.getMaxHealth()) {
				if (goat.level() instanceof ServerLevel serverLevel) {
					feedStack.consume(1, player);
					GoatHealing.heal(serverLevel, goat, "salted_wheat");
					this.playEatingSound();

					if (leavePush) {
						GoatTaming.leaveFollowPushAfterFeeding(serverLevel, goat);
					}
				}

				cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
				return;
			}

			// A pushing goat at full health and out of the love cooldown still eats and stops pushing, even though
			// there is nothing to heal or breed. Other tamed goats at full health keep the old no-op behavior, but
			// the interaction is still consumed so it cannot fall through to mounting.
			if (leavePush) {
				if (goat.level() instanceof ServerLevel serverLevel) {
					feedStack.consume(1, player);
					this.playEatingSound();
					GoatTaming.leaveFollowPushAfterFeeding(serverLevel, goat);
				}

				cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
				return;
			}

			cir.setReturnValue(InteractionResult.CONSUME);
			return;
		}

		if (!stack.is(ModItems.SALTED_WHEAT)
			&& (stack.isEmpty() || stack.is(ModItems.SALT_ON_A_STICK))
			&& GoatRiding.canMount(goat, player)) {
			if (goat.level() instanceof ServerLevel serverLevel) {
				GoatRiding.mount(serverLevel, goat, player);
			}

			cir.setReturnValue(InteractionResult.SUCCESS);
			return;
		}

		// Stage 2: put a missing horn back with a goat horn. A goat with two horns is left alone.
		if (stack.is(Items.GOAT_HORN) && GoatTaming.hornCount(goat) < 2) {
			if (!goat.level().isClientSide()) {
				boolean left = goat.hasLeftHorn();
				boolean right = goat.hasRightHorn();
				boolean installedLeft;

				if (!left && !right) {
					installedLeft = goat.getRandom().nextBoolean();
					left = installedLeft;
					right = !installedLeft;
				} else if (!left) {
					installedLeft = true;
					left = true;
				} else {
					installedLeft = false;
					right = true;
				}

				// A horn installed by a player keeps the sharpness from the item and becomes a normal, dullable horn,
				// including on a wild goat. Natural wild horns are the ones that stay frozen at the default.
				int sharpness = GoatHorns.itemSharpness(stack);
				goat.getEntityData().set(DATA_HAS_LEFT_HORN, left);
				goat.getEntityData().set(DATA_HAS_RIGHT_HORN, right);
				GoatHorns.setSharpness(goat, installedLeft, sharpness);
				GoatHorns.setHornInstalled(goat, installedLeft, true);
				stack.consume(1, player);
				goat.level().playSound(null, goat, SoundEvents.GOAT_HORN_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
				GoatTaming.log("HORN install goat=" + GoatTaming.goatDesc(goat)
					+ " player=" + GoatTaming.playerDesc(player)
					+ " left=" + left + " right=" + right
					+ " sharpness=" + GoatHorns.percent(sharpness) + "%"
					+ " remaining=" + stack.getCount());
			}

			cir.setReturnValue(InteractionResult.SUCCESS);
			return;
		}

		// Salted bread is deadly to goats, like a cookie to a parrot. Another player's tamed goat is protected: the
		// attempt provokes the same ram-and-flee reaction as a hit and the bread is not consumed, so outsiders cannot
		// poison someone else's pet. Wild goats, babies and the owner's own tamed goats still die.
		if (stack.is(ModItems.SALTED_BREAD)) {
			if (goat.level() instanceof ServerLevel serverLevel) {
				if (GoatTaming.isTamed(goat) && !GoatRiding.isOwner(goat, player)) {
					GoatTaming.startHitReaction(
						serverLevel,
						goat,
						player,
						serverLevel.getGameTime(),
						true,
						"salted_bread"
					);
				} else {
					stack.consume(1, player);
					goat.hurtServer(serverLevel, goat.damageSources().playerAttack(player), Float.MAX_VALUE);
				}
			}

			cir.setReturnValue(InteractionResult.SUCCESS);
			return;
		}

	}

	/**
	 * Vanilla dropHorn() is reimplemented only to carry the sharpness and origin into the dropped horn item. The choice
	 * of side, random item motion and the item itself still follow the vanilla method.
	 */
	@Inject(method = "dropHorn", at = @At("HEAD"), cancellable = true)
	private void jgt$dropHorn(CallbackInfoReturnable<Boolean> cir) {
		Goat goat = (Goat)(Object)this;

		if (goat.isBaby()) {
			cir.setReturnValue(false);
			return;
		}

		boolean hasLeft = goat.hasLeftHorn();
		boolean hasRight = goat.hasRightHorn();

		if (!hasLeft && !hasRight) {
			cir.setReturnValue(false);
			return;
		}

		// Horn caps make the horns soft: hitting #snaps_goat_horn no longer knocks one off. Both the vanilla ram and
		// the ridden ram call dropHorn(), so blocking it here covers every horn-snap path. The cap item itself is not
		// consumed; a slime particle burst marks the blocked snap.
		if (GoatHornCaps.isCapped(goat)) {
			if (goat.level() instanceof ServerLevel level) {
				GoatHornCaps.blockHornSnap(level, goat);
			}

			cir.setReturnValue(false);
			return;
		}

		boolean dropLeft;
		if (!hasLeft) {
			dropLeft = false;
		} else if (!hasRight) {
			dropLeft = true;
		} else {
			dropLeft = goat.getRandom().nextBoolean();
		}

		int sharpness = GoatHorns.sharpness(goat, dropLeft);
		GoatHorns.setHornPresent(goat, dropLeft, false);
		GoatHorns.setSharpness(goat, dropLeft, 0);
		GoatHorns.setHornInstalled(goat, dropLeft, false);
		ItemStack item = goat.createHorn();
		GoatHorns.tagHornItem(item, dropLeft, sharpness, goat);
		Vec3 bodyPosition = goat.position();
		double deltaX = Mth.randomBetween(goat.getRandom(), -0.2F, 0.2F);
		double deltaY = Mth.randomBetween(goat.getRandom(), 0.3F, 0.7F);
		double deltaZ = Mth.randomBetween(goat.getRandom(), -0.2F, 0.2F);
		ItemEntity itemEntity = new ItemEntity(
			goat.level(),
			bodyPosition.x(),
			bodyPosition.y(),
			bodyPosition.z(),
			item,
			deltaX,
			deltaY,
			deltaZ
		);
		goat.level().addFreshEntity(itemEntity);
		cir.setReturnValue(true);
	}

	@Inject(method = "getBreedOffspring", at = @At("RETURN"))
	private void jgt$inheritOwner(ServerLevel level, AgeableMob partner, CallbackInfoReturnable<Goat> cir) {
		Goat child = cir.getReturnValue();

		if (child != null) {
			GoatTaming.inheritOwnership(child, (Goat)(Object)this, partner);
		}
	}

	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void jgt$tickBootsPowderSnow(ServerLevel level, CallbackInfo ci) {
		BootsPowderSnow.tick((Goat)(Object)this);
	}

	@Inject(method = "customServerAiStep", at = @At("TAIL"))
	private void jgt$tickTaming(ServerLevel level, CallbackInfo ci) {
		Goat goat = (Goat)(Object)this;
		GoatStartle.tick(level, goat);

		if (GoatStartle.isActive(goat)) {
			// The whole goat is busy lying on its side; no taming, leash, forage, climb, patience or herd logic.
			GoatRiding.cancel(level, goat);
			return;
		}

		GoatRiding.tick(level, goat);

		if (GoatRiding.isRidden(goat)) {
			// A rider takes over movement and all ordinary goat activities wait until dismounting.
			return;
		}

		GoatTaming.tick(level, goat);
		WildGoatLeash.tick(level, goat);
		GoatForage.tick(level, goat);
		GoatClimb.tick(level, goat);
		GoatPatience.tick(level, goat);
		GoatCurse.tickGoat(level, goat);
		GoatOutcastHunt.tick(level, goat);
		GoatHerd.tick(level, goat);
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void jgt$defineSheared(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(jgt$SHEARED, false);
		builder.define(jgt$SADDLED, false);
		builder.define(jgt$RIDE_RAM_TICKS, 0);
		builder.define(jgt$BOOTS, ItemStack.EMPTY);
		builder.define(jgt$LEFT_HORN_SHARPNESS, GoatHorns.defaultSharpnessRaw());
		builder.define(jgt$RIGHT_HORN_SHARPNESS, GoatHorns.defaultSharpnessRaw());
		builder.define(jgt$HORN_CAPPED, false);
	}

	@Override
	public void openCustomInventoryScreen(Player player) {
		GoatRiding.openInventory((Goat)(Object)this, player);
	}

	public LivingEntity getControllingPassenger() {
		return GoatRiding.getControllingPassenger((Goat)(Object)this);
	}

	/**
	 * A player-controlled vehicle is client-authoritative in 26.3, so the server normally skips serverAiStep.
	 * Riding still needs the server-side charge tick and jump-input check, so keep server AI effective for a ridden
	 * goat. The riding activity is empty, hence no ordinary goat brain behavior runs.
	 */
	public boolean isEffectiveAi() {
		Goat goat = (Goat)(Object)this;
		return !goat.isNoAi() && (GoatRiding.isRidden(goat) || goat.isLocalInstanceAuthoritative());
	}

	protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
		return GoatRiding.getRiddenInput((Goat)(Object)this, controller, selfInput);
	}

	protected float getRiddenSpeed(Player controller) {
		return GoatRiding.getRiddenSpeed((Goat)(Object)this);
	}

	protected void tickRidden(Player controller, Vec3 riddenInput) {
		GoatRiding.tickRidden((Goat)(Object)this, controller);
	}

	@Override
	public void onPlayerJump(int jumpAmount) {
		GoatRiding.onPlayerJump((Goat)(Object)this, jumpAmount);
	}

	@Override
	public boolean canJump() {
		Goat goat = (Goat)(Object)this;
		Player rider = GoatRiding.getRider(goat);
		return GoatRiding.isSaddled(goat)
			&& rider != null
			&& GoatRiding.isHoldingControl(rider);
	}

	@Override
	public void handleStartJump(int jumpScale) {
		Goat goat = (Goat)(Object)this;
		GoatRiding.log("JUMP goat=" + GoatTaming.goatDesc(goat) + " scale=" + jumpScale);
	}

	@Override
	public void handleStopJump() {
	}

	@Inject(method = "aiStep", at = @At("TAIL"))
	private void jgt$applyClimbPose(CallbackInfo ci) {
		Goat goat = (Goat)(Object)this;

		if (goat.level() instanceof ServerLevel) {
			GoatClimb.reapplyPose(goat);
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void jgt$saveTaming(ValueOutput output, CallbackInfo ci) {
		GoatTaming.save((Goat)(Object)this, output);
		GoatShearing.save((Goat)(Object)this, output);
		GoatHorns.save((Goat)(Object)this, output);
		GoatRiding.save((Goat)(Object)this, output);
		GoatBoots.save((Goat)(Object)this, output);
		GoatHornCaps.save((Goat)(Object)this, output);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void jgt$loadTaming(ValueInput input, CallbackInfo ci) {
		GoatTaming.load((Goat)(Object)this, input);
		GoatShearing.load((Goat)(Object)this, input);
		GoatHorns.load((Goat)(Object)this, input);
		GoatRiding.load((Goat)(Object)this, input);
		GoatBoots.load((Goat)(Object)this, input);
		GoatHornCaps.load((Goat)(Object)this, input);
		GoatStartle.resetAfterLoad((Goat)(Object)this);
		GoatClimb.resetAfterLoad((Goat)(Object)this);
	}
}
