package com.homi.wardrobe.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionBatchRecorder.Trigger;
import com.homi.common.web.ActionResult;
import com.homi.common.web.PageResponse;
import com.homi.household.application.HouseholdTime;
import com.homi.wardrobe.application.OutfitService;
import com.homi.wardrobe.application.WardrobeService;
import com.homi.wardrobe.application.WardrobeService.ItemFields;
import com.homi.wardrobe.application.WardrobeService.ItemFilter;
import com.homi.wardrobe.application.WardrobeViews.ClothingItemView;
import com.homi.wardrobe.application.WardrobeViews.OutfitSuggestionView;
import com.homi.wardrobe.application.WardrobeViews.OutfitView;
import com.homi.wardrobe.application.WardrobeViews.PhotoResult;
import com.homi.wardrobe.application.WardrobeViews.SuggestionsView;
import com.homi.wardrobe.domain.ClothingCategory;
import com.homi.wardrobe.domain.ClothingColour;
import com.homi.wardrobe.domain.ClothingItem;
import com.homi.wardrobe.domain.ClothingType;
import com.homi.wardrobe.domain.Occasion;
import com.homi.wardrobe.domain.Season;
import com.homi.wardrobe.domain.Warmth;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * API.md §8.9 Wardrobe. Every endpoint is SELF: the household and user come only from
 * {@link HouseholdContext}, and users only ever see their own clothing.
 */
@RestController
@RequestMapping("/api/v1")
class WardrobeController {

    static final int MAX_PAGE_SIZE = 100;
    static final int MAX_SHUFFLE = 20;
    static final String IMAGE_UPLOAD_FAILED = "IMAGE_UPLOAD_FAILED";

    private final WardrobeService wardrobe;
    private final OutfitService outfits;
    private final ActionBatchRecorder recorder;
    private final HouseholdTime time;

    WardrobeController(WardrobeService wardrobe, OutfitService outfits, ActionBatchRecorder recorder,
                       HouseholdTime time) {
        this.wardrobe = wardrobe;
        this.outfits = outfits;
        this.recorder = recorder;
        this.time = time;
    }

    @GetMapping("/wardrobe/items")
    PageResponse<ClothingItemView> list(HouseholdContext context,
                                        @RequestParam(required = false) Set<ClothingCategory> category,
                                        @RequestParam(required = false) Set<ClothingType> clothingType,
                                        @RequestParam(required = false) Set<ClothingColour> colour,
                                        @RequestParam(required = false) Set<Occasion> occasion,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "50") int size) {
        checkPage(page, size);
        List<ClothingItemView> all = wardrobe.list(context.requireHouseholdId(), context.userId(),
                new ItemFilter(category, clothingType, colour, occasion));
        int from = (int) Math.min((long) page * size, all.size());
        int to = Math.min(from + size, all.size());
        return new PageResponse<>(all.subList(from, to), page, size, all.size(), (all.size() + size - 1) / size);
    }

    @PostMapping("/wardrobe/items")
    @ResponseStatus(HttpStatus.CREATED)
    ClothingItemView create(HouseholdContext context, @Valid @RequestBody CreateItemRequest request) {
        return wardrobe.create(context.requireHouseholdId(), context.userId(),
                new ItemFields(Optional.ofNullable(request.name()), request.category(), request.clothingType(),
                        request.colour(), request.occasions(), request.seasons(), request.warmth(), request.rainReady()));
    }

    /** ADR 0032: the photo and the part of the outfit are enough; the other tags are read from the photo. */
    @PostMapping(value = "/wardrobe/items/from-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    PhotoResponse createFromPhoto(HouseholdContext context, @RequestParam ClothingCategory category,
                                  @RequestParam(required = false) ClothingType clothingType,
                                  @RequestPart("file") MultipartFile file) {
        return photoResponse(wardrobe.createFromPhoto(context.requireHouseholdId(), context.userId(), category,
                Optional.ofNullable(clothingType), bytesOf(file)));
    }

    @PatchMapping("/wardrobe/items/{id}")
    ClothingItemView update(HouseholdContext context, @PathVariable UUID id,
                            @Valid @RequestBody UpdateItemRequest request) {
        if (request.name != null && request.name.filter(name -> name.strip().length()
                > ClothingItem.MAX_NAME_LENGTH).isPresent()) {
            throw ValidationException.ofField("name", "TOO_LONG", "Use at most 60 characters.");
        }
        return wardrobe.update(context.requireHouseholdId(), context.userId(), id,
                new ItemFields(request.name, request.category, request.clothingType, request.colour, request.occasions,
                        request.seasons, request.warmth, request.rainReady));
    }

    @DeleteMapping("/wardrobe/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(HouseholdContext context, @PathVariable UUID id) {
        wardrobe.delete(context.requireHouseholdId(), context.userId(), id);
    }

    @PutMapping(value = "/wardrobe/items/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PhotoResponse uploadPhoto(HouseholdContext context, @PathVariable UUID id,
                              @RequestPart("file") MultipartFile file) {
        return photoResponse(wardrobe.uploadPhoto(context.requireHouseholdId(), context.userId(), id, bytesOf(file)));
    }

    private static byte[] bytesOf(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static PhotoResponse photoResponse(PhotoResult result) {
        List<ActionResult.Warning> warnings = result.uploadFailed()
                ? List.of(new ActionResult.Warning(IMAGE_UPLOAD_FAILED,
                        "We couldn't upload the photo. Your item is saved; try the photo again later."))
                : List.of();
        return new PhotoResponse(result.item(), warnings);
    }

    @DeleteMapping("/wardrobe/items/{id}/photo")
    ClothingItemView removePhoto(HouseholdContext context, @PathVariable UUID id) {
        return wardrobe.removePhoto(context.requireHouseholdId(), context.userId(), id);
    }

    /**
     * FR-WARD-04/05: quick ideas by occasion and season. {@code useWeather} is accepted and ignored
     * and {@code weather} is always null here; {@code POST /outfits/options} follows the weather (ADR 0032).
     */
    @GetMapping("/outfits/suggestions")
    SuggestionsResponse suggestions(HouseholdContext context, @RequestParam Occasion occasion,
                                    @RequestParam(required = false) Season season,
                                    @RequestParam(defaultValue = "false") boolean useWeather,
                                    @RequestParam(defaultValue = "0") int shuffle) {
        if (shuffle < 0 || shuffle > MAX_SHUFFLE) {
            throw ValidationException.ofField("shuffle", "OUT_OF_RANGE", "This value is out of range.");
        }
        UUID householdId = context.requireHouseholdId();
        SuggestionsView view = outfits.suggestions(householdId, context.userId(), occasion, season, shuffle,
                time.today(householdId));
        return new SuggestionsResponse(view.suggestions(), view.missingCategories(), null);
    }

    /** FR-WARD-06, J7: an {@code ActionResult} so the wear can be undone and R10 can suggest ironing. */
    @PostMapping("/outfits/wear")
    ActionResult<OutfitView> wear(HouseholdContext context, @Valid @RequestBody OutfitRequest request) {
        UUID householdId = context.requireHouseholdId();
        UUID batchId = recorder.start(householdId, context.userId(), Trigger.OUTFIT_WORN);
        OutfitView outfit = outfits.wear(householdId, context.userId(), request.clothingItemIds(),
                request.occasion(), time.today(householdId), batchId);
        return recorder.attach(ActionResult.of(outfit));
    }

    @GetMapping("/outfits/saved")
    PageResponse<OutfitView> saved(HouseholdContext context, @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "50") int size) {
        checkPage(page, size);
        return outfits.saved(context.requireHouseholdId(), context.userId(), page, size);
    }

    @PostMapping("/outfits/saved")
    @ResponseStatus(HttpStatus.CREATED)
    OutfitView save(HouseholdContext context, @Valid @RequestBody OutfitRequest request) {
        return outfits.save(context.requireHouseholdId(), context.userId(), request.clothingItemIds(),
                request.occasion());
    }

    @DeleteMapping("/outfits/saved/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unsave(HouseholdContext context, @PathVariable UUID id) {
        outfits.unsave(context.requireHouseholdId(), context.userId(), id);
    }

    private static void checkPage(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw ValidationException.ofField(page < 0 ? "page" : "size", "OUT_OF_RANGE",
                    "This value is out of range.");
        }
    }

    record CreateItemRequest(@Nullable @Size(max = 60) String name, @NotNull ClothingCategory category,
                             ClothingType clothingType, @NotNull ClothingColour colour, @NotEmpty @Size(max = 6) Set<Occasion> occasions,
                             @Size(max = 4) Set<Season> seasons, Warmth warmth, Boolean rainReady) {
    }

    /**
     * Field-based so an absent field is left unchanged and JSON {@code null} clears the name. Named
     * apart from the shopping module's {@code UpdateItemRequest}, as schema names must be unique.
     */
    @Schema(name = "UpdateClothingItemRequest")
    static class UpdateItemRequest {

        @JsonProperty
        Optional<String> name;

        @JsonProperty
        ClothingCategory category;

        @JsonProperty
        ClothingType clothingType;

        @JsonProperty
        ClothingColour colour;

        @JsonProperty
        @Size(min = 1, max = 6)
        Set<Occasion> occasions;

        @JsonProperty
        @Size(min = 1, max = 4)
        Set<Season> seasons;

        @JsonProperty
        Warmth warmth;

        @JsonProperty
        Boolean rainReady;
    }

    record OutfitRequest(@NotNull @Size(min = 2, max = 7) List<UUID> clothingItemIds, @NotNull Occasion occasion) {
    }

    /** API.md §8.9: the {@code ClothingItem}, plus {@code warnings} when the upload failed upstream. */
    @Schema(name = "ClothingItemPhotoResponse")
    record PhotoResponse(@JsonUnwrapped ClothingItemView item,
                         @JsonInclude(JsonInclude.Include.NON_EMPTY) List<ActionResult.Warning> warnings) {
    }

    /** API.md §7.7 {@code OutfitSuggestionsResponse}; {@code weather} is always null here. */
    @Schema(name = "OutfitSuggestionsResponse")
    record SuggestionsResponse(List<OutfitSuggestionView> suggestions,
                               @ArraySchema(schema = @Schema(implementation = ClothingCategory.class))
                               List<String> missingCategories,
                               @Nullable OutfitWeather weather) {
    }

    /** API.md §7.7 {@code weather}: reserved; see {@code DayWeather} for the weather in use. */
    @Schema(name = "OutfitWeather")
    record OutfitWeather(String condition, int temperatureC, String source) {
    }
}
