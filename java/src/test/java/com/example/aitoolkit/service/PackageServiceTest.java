package com.example.aitoolkit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.aitoolkit.persistence.PackageEntity;
import com.example.aitoolkit.persistence.PackageRepository;
import com.example.aitoolkit.web.CreatePackageDto;
import com.example.aitoolkit.web.PackageResponseDto;
import java.lang.reflect.RecordComponent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * F-001 to F-004: the package rules, without HTTP. The nine tests of the .NET {@code
 * PackageServiceTests} keep their names in {@code @DisplayName}.
 */
@ExtendWith(MockitoExtension.class)
class PackageServiceTest {

  private static final Instant NOW = Instant.parse("2026-11-23T10:00:00Z");

  @Mock private PackageRepository repository;
  @Mock private RandomGenerator random;

  private PackageService service;

  @BeforeEach
  void setUp() {
    service = new PackageService(repository, Clock.fixed(NOW, ZoneOffset.UTC), random);
  }

  private static CreatePackageDto request(String trackingNumber) {
    return new CreatePackageDto(trackingNumber, null, "Hamburg Hub", "Berlin Distribution Center");
  }

  private static PackageEntity stored(int id, String trackingNumber) {
    PackageEntity entity =
        new PackageEntity(
            trackingNumber, null, "Hamburg Hub", "Berlin Distribution Center", "Created", NOW, "x");
    ReflectionTestUtils.setField(entity, "id", id);
    return entity;
  }

  private void saveAssignsId(int id) {
    when(repository.save(any(PackageEntity.class)))
        .thenAnswer(call -> {
          PackageEntity entity = call.getArgument(0);
          ReflectionTestUtils.setField(entity, "id", id);
          return entity;
        });
  }

  private PackageEntity savedEntity() {
    ArgumentCaptor<PackageEntity> captor = ArgumentCaptor.forClass(PackageEntity.class);
    verify(repository).save(captor.capture());
    return captor.getValue();
  }

  // ---- ported from PackageServiceTests --------------------------------------------------------

  @Test
  @DisplayName("RegisterPackageAsync_WithValidData_CreatesPackage")
  void createsAPackageWithAGeneratedTrackingNumber() {
    CreatePackageDto dto =
        new CreatePackageDto("", "SHIP-001", "Hamburg Hub", "Berlin Distribution Center");
    when(random.nextInt(10000, 99999)).thenReturn(54321);
    saveAssignsId(1);

    PackageResponseDto result = service.register(dto, "test_user");

    assertThat(result.trackingNumber()).matches("PKG-\\d{5}");
    assertThat(result.originWarehouse()).isEqualTo("Hamburg Hub");
    assertThat(result.finalDestination()).isEqualTo("Berlin Distribution Center");
    assertThat(result.currentStatus()).isEqualTo("Created");
    assertThat(result.shipmentReference()).isEqualTo("SHIP-001");
    verify(repository, times(1)).save(any(PackageEntity.class));
  }

  @Test
  @DisplayName("RegisterPackageAsync_WithCustomTrackingNumber_UsesProvidedNumber")
  void usesTheProvidedTrackingNumber() {
    saveAssignsId(1);

    PackageResponseDto result = service.register(request("PKG-12345"), null);

    assertThat(result.trackingNumber()).isEqualTo("PKG-12345");
    verify(repository, times(1)).existsByTrackingNumber("PKG-12345");
    verifyNoInteractions(random);
  }

  @Test
  @DisplayName("RegisterPackageAsync_WithInvalidTrackingNumberFormat_ThrowsArgumentException")
  void rejectsAnInvalidTrackingNumberFormat() {
    assertThatThrownBy(() -> service.register(request("INVALID123"), null))
        .isExactlyInstanceOf(IllegalArgumentException.class)
        .hasMessage("Invalid tracking number format. Expected format: PKG-XXXXX");
    verify(repository, never()).save(any(PackageEntity.class));
  }

  @Test
  @DisplayName("RegisterPackageAsync_WithDuplicateTrackingNumber_ThrowsInvalidOperationException")
  void rejectsADuplicateTrackingNumber() {
    when(repository.existsByTrackingNumber("PKG-12345")).thenReturn(true);

    assertThatThrownBy(() -> service.register(request("PKG-12345"), null))
        .isExactlyInstanceOf(IllegalStateException.class)
        .hasMessage("Tracking number must be unique");
    verify(repository, never()).save(any(PackageEntity.class));
  }

  @Test
  @DisplayName("RegisterPackageAsync_GeneratesUniqueTrackingNumber")
  void generatesADifferentTrackingNumberForEachPackage() {
    when(random.nextInt(10000, 99999)).thenReturn(11111, 22222, 33333);
    saveAssignsId(1);

    String first = service.register(request(null), null).trackingNumber();
    String second = service.register(request(null), null).trackingNumber();
    String third = service.register(request(null), null).trackingNumber();

    assertThat(List.of(first, second, third)).doesNotHaveDuplicates();
  }

  @Test
  @DisplayName("GetPackageByTrackingNumberAsync_ExistingPackage_ReturnsPackage")
  void findsAPackageByTrackingNumber() {
    when(repository.findFirstByTrackingNumber("PKG-12345"))
        .thenReturn(Optional.of(stored(1, "PKG-12345")));

    Optional<PackageResponseDto> result = service.findByTrackingNumber("PKG-12345");

    assertThat(result).get().extracting(PackageResponseDto::trackingNumber).isEqualTo("PKG-12345");
    assertThat(result)
        .get()
        .extracting(PackageResponseDto::originWarehouse)
        .isEqualTo("Hamburg Hub");
  }

  @Test
  @DisplayName("GetPackageByTrackingNumberAsync_NonExistingPackage_ReturnsNull")
  void findsNothingForAnUnknownTrackingNumber() {
    when(repository.findFirstByTrackingNumber("PKG-99999")).thenReturn(Optional.empty());

    assertThat(service.findByTrackingNumber("PKG-99999")).isEmpty();
  }

  @Test
  @DisplayName("GetPackageByIdAsync_ExistingPackage_ReturnsPackage")
  void findsAPackageById() {
    when(repository.findById(1)).thenReturn(Optional.of(stored(1, "PKG-12345")));

    Optional<PackageResponseDto> result = service.findById(1);

    assertThat(result).get().extracting(PackageResponseDto::id).isEqualTo(1);
    assertThat(result).get().extracting(PackageResponseDto::trackingNumber).isEqualTo("PKG-12345");
  }

  @Test
  @DisplayName("GetAllPackagesAsync_ReturnsPackages")
  void listsPackages() {
    when(repository.findAllByOrderByCreatedAtDesc(any(Pageable.class)))
        .thenReturn(List.of(stored(1, "PKG-12345"), stored(2, "PKG-67890")));

    assertThat(service.list(0, 50)).hasSize(2);
  }

  // ---- lookups and paging: more cases --------------------------------------------------------

  @Test
  void findsNothingForAnUnknownId() {
    when(repository.findById(7)).thenReturn(Optional.empty());

    assertThat(service.findById(7)).isEmpty();
  }

  @Test
  void asksTheRepositoryForTheRequestedOffsetAndLimit() {
    when(repository.findAllByOrderByCreatedAtDesc(any(Pageable.class))).thenReturn(List.of());
    ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);

    service.list(5, 10);

    verify(repository).findAllByOrderByCreatedAtDesc(page.capture());
    assertThat(page.getValue().getOffset()).isEqualTo(5);
    assertThat(page.getValue().getPageSize()).isEqualTo(10);
  }

  @Test
  void keepsTheOrderOfTheRepository() {
    when(repository.findAllByOrderByCreatedAtDesc(any(Pageable.class)))
        .thenReturn(List.of(stored(2, "PKG-67890"), stored(1, "PKG-12345")));

    assertThat(service.list(0, 50))
        .extracting(PackageResponseDto::trackingNumber)
        .containsExactly("PKG-67890", "PKG-12345");
  }

  @ParameterizedTest(name = "skip {0}, take {1} fails")
  @CsvSource({"-1, 10", "0, -1"})
  void failsForANegativeSkipOrTake(int skip, int take) {
    assertThatThrownBy(() -> service.list(skip, take)).isInstanceOf(IllegalArgumentException.class);
    verifyNoInteractions(repository);
  }

  // ---- what a new package gets ---------------------------------------------------------------

  @Test
  void storesTheNewPackageWithTheDefaultsAndTheTextsAsGiven() {
    CreatePackageDto dto = new CreatePackageDto("PKG-12345", " ref ", " Hub A ", "\tHub B\t");
    saveAssignsId(1);

    service.register(dto, "alice");

    PackageEntity saved = savedEntity();
    assertThat(saved.getTrackingNumber()).isEqualTo("PKG-12345");
    assertThat(saved.getShipmentReference()).isEqualTo(" ref ");
    assertThat(saved.getOriginWarehouse()).isEqualTo(" Hub A ");
    assertThat(saved.getFinalDestination()).isEqualTo("\tHub B\t");
    assertThat(saved.getCurrentStatus()).isEqualTo("Created");
    assertThat(saved.getCreatedAt()).isEqualTo(NOW);
    assertThat(saved.getCreatedBy()).isEqualTo("alice");
  }

  @Test
  void usesSystemWhenThereIsNoCreator() {
    saveAssignsId(1);

    service.register(request("PKG-12345"), null);

    assertThat(savedEntity().getCreatedBy()).isEqualTo("System");
  }

  @ParameterizedTest(name = "creator \"{0}\" is kept")
  @CsvSource({"alice,alice", "'',''", "' ',' '"})
  void keepsAnyCreatorThatIsGiven(String createdBy, String expected) {
    saveAssignsId(1);

    service.register(request("PKG-12345"), createdBy);

    assertThat(savedEntity().getCreatedBy()).isEqualTo(expected);
  }

  @Test
  void returnsTheStoredPackage() {
    saveAssignsId(42);

    PackageResponseDto result =
        service.register(new CreatePackageDto("PKG-12345", null, "Hub A", "Hub B"), null);

    assertThat(result)
        .isEqualTo(new PackageResponseDto(42, "PKG-12345", null, "Hub A", "Hub B", "Created", NOW));
  }

  @Test
  void doesNotReturnTheCreator() {
    assertThat(PackageResponseDto.class.getRecordComponents())
        .extracting(RecordComponent::getName)
        .containsExactly(
            "id",
            "trackingNumber",
            "shipmentReference",
            "originWarehouse",
            "finalDestination",
            "currentStatus",
            "createdAt");
  }

  // ---- the tracking number format check ------------------------------------------------------

  @ParameterizedTest(name = "\"{0}\" is a valid tracking number")
  @ValueSource(
      strings = {
        "PKG-00000",
        "PKG-99999",
        "PKG-１２３４５", // fullwidth digits, quirk Q3 (A-07)
        "PKG-١٢٣٤٥", // Arabic-Indic digits
        "PKG-12345\n" // .NET IsMatch lets $ match before a final newline
      })
  void acceptsFiveDecimalDigitsOfAnyScript(String trackingNumber) {
    saveAssignsId(1);

    assertThat(service.register(request(trackingNumber), null).trackingNumber())
        .isEqualTo(trackingNumber);
  }

  @ParameterizedTest(name = "\"{0}\" is not a valid tracking number")
  @ValueSource(
      strings = {
        "pkg-12345",
        "PKG-1234",
        "PKG-123456",
        "PKG-12A45",
        "PKG12345",
        " PKG-12345",
        "PKG-12345 ",
        "PKG-12345\r",
        "PKG-12345\n\n",
        "\nPKG-12345",
        " "
      })
  void rejectsEverythingElse(String trackingNumber) {
    assertThatThrownBy(() -> service.register(request(trackingNumber), null))
        .isExactlyInstanceOf(IllegalArgumentException.class)
        .hasMessage("Invalid tracking number format. Expected format: PKG-XXXXX");
    verifyNoInteractions(repository);
  }

  @Test
  void generatesATrackingNumberForAnEmptyOne() {
    when(random.nextInt(10000, 99999)).thenReturn(54321);
    saveAssignsId(1);

    assertThat(service.register(request(""), null).trackingNumber()).isEqualTo("PKG-54321");
  }

  @Test
  void generatesATrackingNumberWhenNoneIsGiven() {
    when(random.nextInt(10000, 99999)).thenReturn(54321);
    saveAssignsId(1);

    assertThat(service.register(request(null), null).trackingNumber()).isEqualTo("PKG-54321");
  }

  // ---- generation ----------------------------------------------------------------------------

  @ParameterizedTest(name = "candidate {0}")
  @ValueSource(ints = {10000, 54321, 99998})
  void formsTheTrackingNumberFromARandomIntegerFrom10000UpTo99999Exclusive(int candidate) {
    when(random.nextInt(10000, 99999)).thenReturn(candidate);
    saveAssignsId(1);

    assertThat(service.register(request(null), null).trackingNumber())
        .isEqualTo("PKG-" + candidate);
  }

  @Test
  void triesAnotherNumberWhileTheCandidateExists() {
    when(random.nextInt(10000, 99999)).thenReturn(11111, 11111, 22222);
    when(repository.existsByTrackingNumber("PKG-11111")).thenReturn(true);
    saveAssignsId(1);

    assertThat(service.register(request(null), null).trackingNumber()).isEqualTo("PKG-22222");
  }

  @Test
  void givesUpAtThe100thCandidateWithoutCheckingIt() {
    when(random.nextInt(10000, 99999)).thenReturn(12345);
    when(repository.existsByTrackingNumber(anyString())).thenReturn(true);

    assertThatThrownBy(() -> service.register(request(null), null))
        .isExactlyInstanceOf(IllegalStateException.class)
        .hasMessage("Unable to generate unique tracking number after maximum attempts");

    verify(random, times(100)).nextInt(10000, 99999);
    verify(repository, times(99)).existsByTrackingNumber(anyString());
    verify(repository, never()).save(any(PackageEntity.class));
  }

  @Test
  void stillSucceedsWhenThe99thCandidateIsFree() {
    AtomicInteger checks = new AtomicInteger();
    when(random.nextInt(10000, 99999)).thenReturn(12345);
    when(repository.existsByTrackingNumber(anyString()))
        .thenAnswer(call -> checks.incrementAndGet() < 99);
    saveAssignsId(1);

    assertThat(service.register(request(null), null).trackingNumber()).isEqualTo("PKG-12345");
    verify(random, times(99)).nextInt(10000, 99999);
  }
}
