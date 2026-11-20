using AiToolkitNetApi.Models;
using AiToolkitNetApi.Models.DTOs;
using AiToolkitNetApi.Repositories;
using AiToolkitNetApi.Services;
using NSubstitute;
using Xunit;

namespace AiToolkitNetApi.Tests.Unit;

/// <summary>
/// Unit tests for PackageService
/// </summary>
public class PackageServiceTests
{
    private readonly IPackageRepository _mockRepository;
    private readonly PackageService _service;

    public PackageServiceTests()
    {
        _mockRepository = Substitute.For<IPackageRepository>();
        _service = new PackageService(_mockRepository);
    }

    [Fact]
    public async Task RegisterPackageAsync_WithValidData_CreatesPackage()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Distribution Center",
            ShipmentReference = "SHIP-001"
        };

        _mockRepository
            .TrackingNumberExistsAsync(Arg.Any<string>())
            .Returns(false);

        _mockRepository
            .CreateAsync(Arg.Any<Package>())
            .Returns(callInfo => 
            { 
                var p = callInfo.Arg<Package>();
                p.Id = 1; 
                return p; 
            });

        // Act
        var result = await _service.RegisterPackageAsync(createDto, "test_user");

        // Assert
        Assert.NotNull(result);
        Assert.NotNull(result.TrackingNumber);
        Assert.Matches(@"^PKG-\d{5}$", result.TrackingNumber);
        Assert.Equal("Hamburg Hub", result.OriginWarehouse);
        Assert.Equal("Berlin Distribution Center", result.FinalDestination);
        Assert.Equal("Created", result.CurrentStatus);
        Assert.Equal("SHIP-001", result.ShipmentReference);

        await _mockRepository.Received(1).CreateAsync(Arg.Any<Package>());
    }

    [Fact]
    public async Task RegisterPackageAsync_WithCustomTrackingNumber_UsesProvidedNumber()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            TrackingNumber = "PKG-12345",
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Distribution Center"
        };

        _mockRepository
            .TrackingNumberExistsAsync("PKG-12345")
            .Returns(false);

        _mockRepository
            .CreateAsync(Arg.Any<Package>())
            .Returns(callInfo => 
            { 
                var p = callInfo.Arg<Package>();
                p.Id = 1; 
                return p; 
            });

        // Act
        var result = await _service.RegisterPackageAsync(createDto);

        // Assert
        Assert.Equal("PKG-12345", result.TrackingNumber);
        await _mockRepository.Received(1).TrackingNumberExistsAsync("PKG-12345");
    }

    [Fact]
    public async Task RegisterPackageAsync_WithInvalidTrackingNumberFormat_ThrowsArgumentException()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            TrackingNumber = "INVALID123",
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Distribution Center"
        };

        // Act & Assert
        var exception = await Assert.ThrowsAsync<ArgumentException>(
            () => _service.RegisterPackageAsync(createDto));

        Assert.Contains("Invalid tracking number format", exception.Message);
        await _mockRepository.DidNotReceive().CreateAsync(Arg.Any<Package>());
    }

    [Fact]
    public async Task RegisterPackageAsync_WithDuplicateTrackingNumber_ThrowsInvalidOperationException()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            TrackingNumber = "PKG-12345",
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Distribution Center"
        };

        _mockRepository
            .TrackingNumberExistsAsync("PKG-12345")
            .Returns(true);

        // Act & Assert
        var exception = await Assert.ThrowsAsync<InvalidOperationException>(
            () => _service.RegisterPackageAsync(createDto));

        Assert.Contains("Tracking number must be unique", exception.Message);
        await _mockRepository.DidNotReceive().CreateAsync(Arg.Any<Package>());
    }

    [Fact]
    public async Task RegisterPackageAsync_GeneratesUniqueTrackingNumber()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Distribution Center"
        };

        var generatedNumbers = new List<string>();

        _mockRepository
            .TrackingNumberExistsAsync(Arg.Any<string>())
            .Returns(false);

        _mockRepository
            .CreateAsync(Arg.Any<Package>())
            .Returns(callInfo =>
            {
                var p = callInfo.Arg<Package>();
                generatedNumbers.Add(p.TrackingNumber);
                p.Id = 1;
                return p;
            });

        // Act
        var result1 = await _service.RegisterPackageAsync(createDto);
        var result2 = await _service.RegisterPackageAsync(createDto);
        var result3 = await _service.RegisterPackageAsync(createDto);

        // Assert
        Assert.NotEqual(result1.TrackingNumber, result2.TrackingNumber);
        Assert.NotEqual(result2.TrackingNumber, result3.TrackingNumber);
        Assert.NotEqual(result1.TrackingNumber, result3.TrackingNumber);
    }

    [Fact]
    public async Task GetPackageByTrackingNumberAsync_ExistingPackage_ReturnsPackage()
    {
        // Arrange
        var package = new Package
        {
            Id = 1,
            TrackingNumber = "PKG-12345",
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Distribution Center",
            CurrentStatus = "Created",
            CreatedAt = DateTime.UtcNow
        };

        _mockRepository
            .GetByTrackingNumberAsync("PKG-12345")
            .Returns(package);

        // Act
        var result = await _service.GetPackageByTrackingNumberAsync("PKG-12345");

        // Assert
        Assert.NotNull(result);
        Assert.Equal("PKG-12345", result.TrackingNumber);
        Assert.Equal("Hamburg Hub", result.OriginWarehouse);
    }

    [Fact]
    public async Task GetPackageByTrackingNumberAsync_NonExistingPackage_ReturnsNull()
    {
        // Arrange
        _mockRepository
            .GetByTrackingNumberAsync("PKG-99999")
            .Returns((Package?)null);

        // Act
        var result = await _service.GetPackageByTrackingNumberAsync("PKG-99999");

        // Assert
        Assert.Null(result);
    }

    [Fact]
    public async Task GetPackageByIdAsync_ExistingPackage_ReturnsPackage()
    {
        // Arrange
        var package = new Package
        {
            Id = 1,
            TrackingNumber = "PKG-12345",
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Distribution Center",
            CurrentStatus = "Created",
            CreatedAt = DateTime.UtcNow
        };

        _mockRepository
            .GetByIdAsync(1)
            .Returns(package);

        // Act
        var result = await _service.GetPackageByIdAsync(1);

        // Assert
        Assert.NotNull(result);
        Assert.Equal(1, result.Id);
        Assert.Equal("PKG-12345", result.TrackingNumber);
    }

    [Fact]
    public async Task GetAllPackagesAsync_ReturnsPackages()
    {
        // Arrange
        var packages = new List<Package>
        {
            new() { Id = 1, TrackingNumber = "PKG-12345", OriginWarehouse = "Hamburg Hub", 
                FinalDestination = "Berlin", CurrentStatus = "Created", CreatedAt = DateTime.UtcNow },
            new() { Id = 2, TrackingNumber = "PKG-67890", OriginWarehouse = "Munich Hub", 
                FinalDestination = "Frankfurt", CurrentStatus = "Created", CreatedAt = DateTime.UtcNow }
        };

        _mockRepository
            .GetAllAsync(0, 50)
            .Returns(packages);

        // Act
        var result = await _service.GetAllPackagesAsync(0, 50);

        // Assert
        Assert.NotNull(result);
        Assert.Equal(2, result.Count());
    }
}
