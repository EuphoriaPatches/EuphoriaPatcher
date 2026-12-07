package com.euphoriapatches.euphoria_patcher.neoforge.mixin;

import com.euphoriapatches.euphoria_patcher.EuphoriaPatcher;
import com.euphoriapatches.euphoria_patcher.integration.ShaderLoader;
import com.euphoriapatches.euphoria_patcher.logging.EuphoriaLogger;
import com.euphoriapatches.euphoria_patcher.services.ShaderDetector;
import com.euphoriapatches.euphoria_patcher.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;

import static com.euphoriapatches.euphoria_patcher.neoforge.mixin.EuphoriaMixinPlugin.IRIS_HEADER_ENTRY_CLASS;

@Pseudo
@Mixin(targets = IRIS_HEADER_ENTRY_CLASS, remap = false)
public class IrisHeaderEntryMixin {

    @Unique
    private static String euphoriaPatcher$EuphoriaURL = "https://euphoriapatches.com/support";

    @Unique
    private long euphoriaPatcher$buttonHoverStartTime = 0;

    @Unique
    private boolean euphoriaPatcher$isCurrentlyHovering = false;

    @Unique
    private static boolean euphoriaPatcher$hasShownExtendedTooltip = false;

    @Unique
    private static final String euphoriaPatcher$BUTTON_SUPPORT_KEY = "euphoria_patcher.button.support";
    @Unique
    private static final String euphoriaPatcher$BUTTON_UPDATE_KEY = "euphoria_patcher.button.update";
    @Unique
    private static final String euphoriaPatcher$TOOLTIP_SUPPORT_KEY = "euphoria_patcher.tooltip.support";
    @Unique
    private static final String euphoriaPatcher$TOOLTIP_UPDATE_KEY = "euphoria_patcher.tooltip.update";
    @Unique
    private static final String euphoriaPatcher$TOOLTIP_REMOVE_KEY = "euphoria_patcher.tooltip.remove";
    @Unique
    private static final String euphoriaPatcher$TOOLTIP_REMOVE_HINT_KEY = "euphoria_patcher.tooltip.remove.hint";

    @Unique
    private static final int euphoriaPatcher$MIN_SIDE_BUTTON_WIDTH = 42;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false, require = 0)
    private void onConstructor(CallbackInfo ci) {
        try {
            EuphoriaPatcher instance = EuphoriaPatcher.getInstance();
            ShaderDetector shaderDetector = instance.getShaderDetector();
            Path currentShaderPackPath = ShaderLoader.getCurrentShaderpackPath();

            String buttonTextKey = euphoriaPatcher$BUTTON_SUPPORT_KEY;
            int buttonColor = 0; // 1=Red, 2=Green, 3=Blue, 0=Purple

            boolean isUpdateAvailable = euphoriaPatcher$isUpdateAvailable(shaderDetector, currentShaderPackPath);
            if (isUpdateAvailable) {
                buttonTextKey = euphoriaPatcher$BUTTON_UPDATE_KEY;
                buttonColor = 2; // Green
                euphoriaPatcher$EuphoriaURL = EuphoriaPatcher.EP_DOWNLOAD_URL;
            } else {
                euphoriaPatcher$EuphoriaURL = "https://euphoriapatches.com/support";
            }

            if (euphoriaPatcher$isShaderOptionsScreenOpen() && shaderDetector.isEuphoriaPatchesShader(currentShaderPackPath)) {
                UserPersistentData.recordFirstEPOptionsTimestampIfAbsent();
            }

            if (euphoriaPatcher$shouldShowEPButton())
                euphoriaPatcher$addEPIrisButton(buttonTextKey, buttonColor);
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Failed to add Iris EP button: " + e.getMessage());
            euphoriaPatcher$debugLog(EuphoriaLogger.getStackTrace(e));
        }
    }

    @Inject(method = "render", at = @At("TAIL"), remap = false, require = 0)
    private void onRenderContent10Params(@Coerce Object guiGraphics, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float tickDelta, CallbackInfo ci) {
        euphoriaPatcher$renderTooltipImpl(guiGraphics);
        euphoriaPatcher$recolorEPButtonWhileShift();
    }

    @Inject(method = {"renderContent(Lnet/minecraft/client/gui/GuiGraphics;IIZF)V", "extractContent(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZF)V"}, at = @At("TAIL"), remap = false, require = 0)
    private void onRenderContent5Params(@Coerce Object guiGraphics, int mouseX, int mouseY, boolean hovered, float tickDelta, CallbackInfo ci) {
        euphoriaPatcher$renderTooltipImpl(guiGraphics);
        euphoriaPatcher$recolorEPButtonWhileShift();
    }

    // 26.4+
    @Inject(method = "extractContent(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Z)V", at = @At("TAIL"), remap = false, require = 0)
    private void onRenderContentExtractor(@Coerce Object guiGraphics, boolean hovered, CallbackInfo ci) {
        euphoriaPatcher$renderTooltipImpl(guiGraphics);
        euphoriaPatcher$recolorEPButtonWhileShift();
    }

    @Unique
    private void euphoriaPatcher$renderTooltipImpl(Object guiGraphics) {
        try {
            Object utilityButtons = ReflectionUtils.getFieldValue(this, "utilityButtons");
            Object resetButton = ReflectionUtils.getFieldValue(this, "resetButton");

            if (utilityButtons == null) {
                return;
            }

            euphoriaPatcher$renderTooltip(guiGraphics, utilityButtons, resetButton);
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Error rendering tooltip: " + e.getMessage());
            euphoriaPatcher$debugLog(EuphoriaLogger.getStackTrace(e));
        }
    }

    @Unique
    private boolean euphoriaPatcher$shouldShowEPButton() {
        EuphoriaPatcher instance = EuphoriaPatcher.getInstance();
        ShaderDetector shaderDetector = instance.getShaderDetector();
        Path currentShaderPackPath = ShaderLoader.getCurrentShaderpackPath();

        boolean isUpdateAvailable = euphoriaPatcher$isUpdateAvailable(shaderDetector, currentShaderPackPath);

        UserPersistentData.PersistentShaderData data = UserPersistentData.load();
        boolean userAllowsSupportButton = false;
        if (data.supportEPButtonVisible == null || data.supportEPButtonVisible) {
            euphoriaPatcher$debugLog("User has not dismissed EP support button");
            userAllowsSupportButton = true;
        } else {
            euphoriaPatcher$debugLog("User has dismissed EP support button - not adding button");
        }
        boolean shouldShowSupportButton = shaderDetector.noDevVersionsInstalled() && userAllowsSupportButton;

        boolean secondCondition = shouldShowSupportButton || isUpdateAvailable;

        return shaderDetector.isEuphoriaPatchesShader(currentShaderPackPath) && secondCondition;
    }

    @Unique
    private boolean euphoriaPatcher$isShaderOptionsScreenOpen() {
        try {
            Object screen = ReflectionUtils.getFieldValue(this, "screen");
            if (screen == null) {
                return false;
            }
            Object optionMenuOpen = ReflectionUtils.getFieldValue(screen, "optionMenuOpen");
            if (!(optionMenuOpen instanceof Boolean)) {
                euphoriaPatcher$debugLog("Could not read optionMenuOpen from ShaderPackScreen");
                return false;
            }
            return (Boolean) optionMenuOpen;
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Error checking if shader options screen is open: " + e.getMessage());
            return false;
        }
    }

    @Unique
    private boolean euphoriaPatcher$isShiftDown() {
        try {
            // Try Minecraft.getInstance().hasShiftDown() first (newer versions)
            Minecraft minecraft = Minecraft.getInstance();
            try {
                java.lang.reflect.Method method = Minecraft.class.getMethod("hasShiftDown");
                return (boolean) method.invoke(minecraft);
            } catch (Exception e) {
                // Fallback to Screen.hasShiftDown() static method (older versions)
                java.lang.reflect.Method method = Screen.class.getMethod("hasShiftDown");
                return (boolean) method.invoke(null);
            }
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Error detecting shift key: " + e.getMessage());
        }
        return false;
    }

    @Unique
    private void euphoriaPatcher$recolorEPButtonWhileShift() {
        try {
            Object utilityButtons = ReflectionUtils.getFieldValue(this, "utilityButtons");
            Object resetButton = ReflectionUtils.getFieldValue(this, "resetButton");

            if (utilityButtons == null) {
                return;
            }

            // Check if update is available
            EuphoriaPatcher instance = EuphoriaPatcher.getInstance();
            ShaderDetector shaderDetector = instance.getShaderDetector();
            Path currentShaderPackPath = ShaderLoader.getCurrentShaderpackPath();
            boolean isUpdateAvailable = euphoriaPatcher$isUpdateAvailable(shaderDetector, currentShaderPackPath);

            boolean shiftDown = euphoriaPatcher$hasShownExtendedTooltip && euphoriaPatcher$isShiftDown();

            MutableComponent buttonText;
            if (isUpdateAvailable) {
                // Update available: always green, ignore shift
                buttonText = Component.translatable(euphoriaPatcher$BUTTON_UPDATE_KEY).withStyle(ChatFormatting.GREEN);
            } else if (shiftDown) {
                // No update, shift held: red
                buttonText = Component.translatable(euphoriaPatcher$BUTTON_SUPPORT_KEY).withStyle(ChatFormatting.RED);
            } else {
                // No update, normal: purple
                buttonText = Component.translatable(euphoriaPatcher$BUTTON_SUPPORT_KEY).withStyle(ChatFormatting.LIGHT_PURPLE);
            }

            Object children = utilityButtons.getClass().getMethod("children").invoke(utilityButtons);
            Iterable<?> childrenIterable = (Iterable<?>) children;
            Class<?> textButtonElementClass = Class.forName("net.irisshaders.iris.gui.element.IrisElementRow$TextButtonElement");

            for (Object child : childrenIterable) {
                if (textButtonElementClass.isInstance(child) && child != resetButton) {
                    java.lang.reflect.Field textField = child.getClass().getField("text");
                    textField.setAccessible(true);
                    textField.set(child, buttonText);
                    break;
                }
            }
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Error recoloring EP button: " + e.getMessage());
        }
    }

    @Unique
    private void euphoriaPatcher$addEPIrisButton(String buttonTextKey, int buttonColor) {
        try {
            Object utilityButtons = ReflectionUtils.getFieldValue(this, "utilityButtons");
            Object screen = ReflectionUtils.getFieldValue(this, "screen");

            if (utilityButtons == null) {
                euphoriaPatcher$debugLog("utilityButtons field not found");
                return;
            }

            ChatFormatting buttonColorFormatting;
            switch (buttonColor) {
                case 1:
                    buttonColorFormatting = ChatFormatting.RED;
                    break;
                case 2:
                    buttonColorFormatting = ChatFormatting.GREEN;
                    break;
                case 3:
                    buttonColorFormatting = ChatFormatting.BLUE;
                    break;
                default:
                    buttonColorFormatting = ChatFormatting.LIGHT_PURPLE;
                    break;
            }

            @SuppressWarnings("null")
            MutableComponent buttonText = Component.translatable(buttonTextKey).withStyle(buttonColorFormatting);
            Minecraft minecraft = Minecraft.getInstance();

            Object supportEPButton = euphoriaPatcher$createIrisButton(buttonText, () -> euphoriaPatcher$handleSupportEPButtonClick(minecraft, screen));
            int width = Math.max(euphoriaPatcher$MIN_SIDE_BUTTON_WIDTH, minecraft.font.width(buttonText) + 8);
            euphoriaPatcher$addButtonToRow(utilityButtons, supportEPButton, width);
            euphoriaPatcher$debugLog("Successfully added Iris EP button");
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Error in addEPIrisButton: " + e.getMessage());
            euphoriaPatcher$debugLog(EuphoriaLogger.getStackTrace(e));
        }
    }

    @Unique
    private Object euphoriaPatcher$createIrisButton(Object buttonText, Runnable action) throws Exception {
        Class<?> textButtonElementClass = Class.forName("net.irisshaders.iris.gui.element.IrisElementRow$TextButtonElement");

        for (java.lang.reflect.Constructor<?> ctor : textButtonElementClass.getConstructors()) {
            Class<?>[] paramTypes = ctor.getParameterTypes();
            if (paramTypes.length == 2) {
                Class<?> actionClass = paramTypes[1];
                Object actionProxy = java.lang.reflect.Proxy.newProxyInstance(
                    actionClass.getClassLoader(),
                    new Class<?>[] { actionClass },
                    (proxy, method, args) -> {
                        action.run();
                        return true;
                    }
                );
                return ctor.newInstance(buttonText, actionProxy);
            }
        }
        throw new Exception("Could not find TextButtonElement constructor");
    }

    @Unique
    private void euphoriaPatcher$addButtonToRow(Object utilityButtons, Object button, int width) throws Exception {
        for (java.lang.reflect.Method method : utilityButtons.getClass().getMethods()) {
            if (method.getName().equals("add") && method.getParameterCount() == 2) {
                Class<?>[] paramTypes = method.getParameterTypes();
                if (paramTypes[1] == int.class || paramTypes[1] == Integer.class) {
                    method.invoke(utilityButtons, button, width);
                    return;
                }
            }
        }
        throw new Exception("Could not find add method on utilityButtons");
    }

    @Unique
    private void euphoriaPatcher$handleSupportEPButtonClick(Minecraft minecraft, Object screen) {
        try {
            euphoriaPatcher$playButtonClickSound();

            if (euphoriaPatcher$hasShownExtendedTooltip && euphoriaPatcher$isShiftDown()) {
                euphoriaPatcher$debugLog("Pressed Shift while clicking EP button - removing button");
                UserPersistentData.save(UserPersistentData.SaveData.of(UserPersistentData.DataField.SUPPORT_EP_BUTTON, false));
                euphoriaPatcher$refreshOptionListAfterDismiss();
                return;
            }

            Class<?> confirmLinkScreenClass = Class.forName("net.minecraft.client.gui.screens.ConfirmLinkScreen");

            java.lang.reflect.Constructor<?> constructor = null;
            Class<?> consumerClass = null;
            boolean useUri = false;

            for (java.lang.reflect.Constructor<?> ctor : confirmLinkScreenClass.getConstructors()) {
                Class<?>[] paramTypes = ctor.getParameterTypes();
                if (paramTypes.length == 3 && paramTypes[2] == boolean.class) {
                    if (paramTypes[1] == String.class) {
                        // Minecraft <= 26.2: ConfirmLinkScreen(BooleanConsumer, String, boolean)
                        constructor = ctor;
                        consumerClass = paramTypes[0];
                        useUri = false;
                        break;
                    } else if (paramTypes[1] == java.net.URI.class) {
                        // Minecraft 26.3+: ConfirmLinkScreen(BooleanConsumer, URI, boolean)
                        constructor = ctor;
                        consumerClass = paramTypes[0];
                        useUri = true;
                        break;
                    }
                }
            }

            if (constructor == null || consumerClass == null) {
                euphoriaPatcher$debugLog("Could not find ConfirmLinkScreen constructor");
                return;
            }

            Object booleanConsumer = java.lang.reflect.Proxy.newProxyInstance(
                consumerClass.getClassLoader(),
                new Class<?>[] { consumerClass },
                (proxy, method, args) -> {
                    if (args != null && args.length > 0 && args[0] instanceof Boolean) {
                        boolean confirmed = (boolean) args[0];
                        if (confirmed) {
                            euphoriaPatcher$openUrl();
                        }
                        try {
                            euphoriaPatcher$setScreen(minecraft, screen);
                        } catch (Exception e) {
                            euphoriaPatcher$debugLog("Error returning to previous screen: " + e.getMessage());
                        }
                    }
                    return null;
                }
            );

            Object urlArg = useUri ? java.net.URI.create(euphoriaPatcher$EuphoriaURL) : euphoriaPatcher$EuphoriaURL;
            Object confirmScreen = constructor.newInstance(booleanConsumer, urlArg, true);
            euphoriaPatcher$setScreen(minecraft, confirmScreen);
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Error handling button click: " + e.getMessage());
            euphoriaPatcher$debugLog(EuphoriaLogger.getStackTrace(e));
        }
    }

    @Unique
    private void euphoriaPatcher$setScreen(Object minecraft, Object screen) throws Exception {
        Class<?> screenClass = Screen.class;

        // Try modern path first: minecraft.gui.setScreen(screen)
        try {
            Object gui = minecraft.getClass().getField("gui").get(minecraft);
            gui.getClass().getMethod("setScreen", screenClass).invoke(gui, screen);
            euphoriaPatcher$debugLog("setScreen succeeded via minecraft.gui.setScreen");
            return;
        } catch (NoSuchFieldException | NoSuchMethodException ignored) {}

        // Fallback: legacy direct minecraft.setScreen(screen)
        try {
            minecraft.getClass().getMethod("setScreen", screenClass).invoke(minecraft, screen);
            euphoriaPatcher$debugLog("setScreen succeeded via minecraft.setScreen");
            return;
        } catch (NoSuchMethodException ignored) {}

        throw new Exception("Could not find a working setScreen method on Minecraft or Minecraft.gui");
    }

    @Unique
    private void euphoriaPatcher$playButtonClickSound() {
        try {
            Class<?> guiUtilClass = Class.forName("net.irisshaders.iris.gui.GuiUtil");
            guiUtilClass.getMethod("playButtonClickSound").invoke(null);
        } catch (Exception e) {
            // GuiUtil might not exist in all versions, skip sound
        }
    }

    @Unique
    private void euphoriaPatcher$openUrl() {
        try {
            // Minecraft 26.3+: Blaze3D.openUri(URI) replaced Util.getPlatform().openUri(String)
            try {
                Class<?> blaze3dClass = Class.forName("com.mojang.blaze3d.Blaze3D");
                blaze3dClass.getMethod("openUri", java.net.URI.class).invoke(null, java.net.URI.create(euphoriaPatcher$EuphoriaURL));
                euphoriaPatcher$debugLog("Successfully opened URL");
                return;
            } catch (ClassNotFoundException | NoSuchMethodException ignored) {}

            Class<?> utilClass;
            try {
                utilClass = Class.forName("net.minecraft.Util");
            } catch (ClassNotFoundException ex) {
                utilClass = Class.forName("net.minecraft.util.Util");
            }
            Object platform = utilClass.getMethod("getPlatform").invoke(null);
            platform.getClass().getMethod("openUri", String.class).invoke(platform, euphoriaPatcher$EuphoriaURL);
            euphoriaPatcher$debugLog("Successfully opened URL");
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Failed to open URL: " + e.getMessage());
        }
    }

    @Unique
    private void euphoriaPatcher$refreshOptionListAfterDismiss() {
        Object optionList = euphoriaPatcher$resolveOptionListFromScreen();
        if (optionList == null) {
            euphoriaPatcher$debugLog("Could not resolve ShaderPackOptionList from header entry");
            return;
        }

        boolean rebuilt = euphoriaPatcher$invokeIfPresent(optionList, "rebuild");
        boolean refreshed = euphoriaPatcher$invokeIfPresent(optionList, "refresh");
        if (!rebuilt && !refreshed) {
            euphoriaPatcher$debugLog("No rebuild/refresh method found on ShaderPackOptionList");
        }
    }

    @Unique
    private Object euphoriaPatcher$resolveOptionListFromScreen() {
        try {
            Object screen = ReflectionUtils.getFieldValue(this, "screen");
            if (screen == null) {
                return null;
            }

            Class<?> optionListClass = Class.forName("net.irisshaders.iris.gui.element.ShaderPackOptionList");
            return euphoriaPatcher$findFieldValueByType(screen, optionListClass);
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Error resolving ShaderPackOptionList from screen: " + e.getMessage());
        }

        return null;
    }

    @Unique
    private Object euphoriaPatcher$findFieldValueByType(Object owner, Class<?> targetType) {
        Class<?> clazz = owner.getClass();
        while (clazz != null) {
            for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(owner);
                    if (value != null && targetType.isInstance(value)) {
                        return value;
                    }
                } catch (Exception ignored) {
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    @Unique
    private boolean euphoriaPatcher$invokeIfPresent(Object target, String methodName) {
        try {
            target.getClass().getMethod(methodName).invoke(target);
            return true;
        } catch (NoSuchMethodException ignored) {
            return false;
        } catch (Exception e) {
            euphoriaPatcher$debugLog("Failed to invoke " + methodName + " on ShaderPackOptionList: " + e.getMessage());
            return false;
        }
    }

    @Unique
    private void euphoriaPatcher$renderTooltip(Object guiGraphics, Object utilityButtons, Object resetButton) throws Exception {
        Minecraft minecraft = Minecraft.getInstance();

        Object children = utilityButtons.getClass().getMethod("children").invoke(utilityButtons);
        Iterable<?> childrenIterable = (Iterable<?>) children;

        Class<?> textButtonElementClass = Class.forName("net.irisshaders.iris.gui.element.IrisElementRow$TextButtonElement");

        for (Object child : childrenIterable) {
            if (textButtonElementClass.isInstance(child) && child != resetButton) {
                boolean isHovered = (boolean) child.getClass().getMethod("isHovered").invoke(child);

                // Check if focused (child should be Renderable)
                boolean isFocused = false;
                if (child instanceof Renderable) {
                    try {
                        isFocused = (boolean) child.getClass().getMethod("isFocused").invoke(child);
                    } catch (Exception e) {
                        // isFocused might not exist, ignore
                    }
                }

                if (isHovered || isFocused) {
                    // Track hover time and set permanent flag when threshold is reached
                    if (!euphoriaPatcher$hasShownExtendedTooltip) {
                        long currentTime = System.currentTimeMillis();
                        if (!euphoriaPatcher$isCurrentlyHovering) {
                            euphoriaPatcher$buttonHoverStartTime = currentTime;
                            euphoriaPatcher$isCurrentlyHovering = true;
                        }
                        long hoverDuration = currentTime - euphoriaPatcher$buttonHoverStartTime;
                        if (hoverDuration >= 1715) {
                            euphoriaPatcher$hasShownExtendedTooltip = true;
                        }
                    }

                    // Get tooltip text and color based on shift state and update availability
                    boolean shiftDown = euphoriaPatcher$hasShownExtendedTooltip && euphoriaPatcher$isShiftDown();
                    EuphoriaPatcher instance = EuphoriaPatcher.getInstance();
                    ShaderDetector shaderDetector = instance.getShaderDetector();
                    Path currentShaderPackPath = ShaderLoader.getCurrentShaderpackPath();
                    boolean isUpdateAvailable = euphoriaPatcher$isUpdateAvailable(shaderDetector, currentShaderPackPath);

                    String tooltipKey;
                    ChatFormatting colorFormatting;
                    boolean appendRemoveHint = false;

                    if (isUpdateAvailable) { // Has higher priority over shift key
                        tooltipKey = euphoriaPatcher$TOOLTIP_UPDATE_KEY;
                        colorFormatting = ChatFormatting.GREEN;
                    } else if (shiftDown) {
                        tooltipKey = euphoriaPatcher$TOOLTIP_REMOVE_KEY;
                        colorFormatting = ChatFormatting.RED;
                    } else {
                        tooltipKey = euphoriaPatcher$TOOLTIP_SUPPORT_KEY;
                        appendRemoveHint = euphoriaPatcher$hasShownExtendedTooltip;
                        colorFormatting = ChatFormatting.LIGHT_PURPLE;
                    }
                    MutableComponent tooltipText = Component.translatable(tooltipKey).withStyle(colorFormatting);
                    if (appendRemoveHint) {
                        tooltipText.append(Component.literal(" "));
                        tooltipText.append(Component.translatable(euphoriaPatcher$TOOLTIP_REMOVE_HINT_KEY).withStyle(colorFormatting));
                    }
                    // Get ScreenRectangle from Iris button
                    Object rect = child.getClass().getMethod("getRectangle").invoke(child);
                    int rightBound = (int) rect.getClass().getMethod("getBoundInDirection", ScreenDirection.class).invoke(rect, ScreenDirection.RIGHT);

                    // Get y position
                    Object position = rect.getClass().getMethod("position").invoke(rect);
                    int yPos = (int) position.getClass().getMethod("y").invoke(position);
                    if (tooltipText == null) return;
                    int textWidth = minecraft.font.width(tooltipText);
                    int tooltipX = rightBound - (textWidth + 10);
                    int tooltipY = yPos - 16;

                    final int finalTooltipX = tooltipX;
                    final int finalTooltipY = tooltipY;

                    Class<?> shaderPackScreenClass = Class.forName("net.irisshaders.iris.gui.screen.ShaderPackScreen");
                    Object renderQueue = shaderPackScreenClass.getField("TOP_LAYER_RENDER_QUEUE").get(null);
                    Class<?> guiUtilClass = Class.forName("net.irisshaders.iris.gui.GuiUtil");

                    Runnable renderTask = () -> {
                        try {
                            guiUtilClass.getMethod("drawTextPanel", minecraft.font.getClass(), guiGraphics.getClass(), Component.class, int.class, int.class)
                                .invoke(null, minecraft.font, guiGraphics, tooltipText, finalTooltipX, finalTooltipY);
                        } catch (Exception e) {
                            euphoriaPatcher$debugLog("Error in render task: " + e.getMessage());
                        }
                    };
                    renderQueue.getClass().getMethod("add", Object.class).invoke(renderQueue, renderTask);
                } else {
                    // Reset hover tracking (but keep extended tooltip flag)
                    euphoriaPatcher$isCurrentlyHovering = false;
                }
                break;
            }
        }
    }

    @Unique
    private boolean euphoriaPatcher$isUpdateAvailable(ShaderDetector shaderDetector, Path currentShaderPackPath) {
        return UpdateChecker.shouldUserUpdate() &&
                VersionComparator.isNewerVersion(UpdateChecker.getNewModVersion(), shaderDetector.readVersionFromPackJson(currentShaderPackPath));
    }

    @Unique
    private void euphoriaPatcher$debugLog(String message) {
        EuphoriaLogger.debugLog("[IrisHeaderEntryMixin] " + message);
    }
}
