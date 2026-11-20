using AiToolkitNetApi.Models.DTOs;
using System.Net;
using System.Net.Http.Json;
using Xunit;

namespace AiToolkitNetApi.Tests.Integration;

/// <summary>
/// Integration tests for Package Registration API (US-1)
/// </summary>
public class PackageRegistrationTests : IClassFixture<CustomWebApplicationFactory>
{
    private readonly HttpClient _client;

    public PackageRegistrationTests(CustomWebApplicationFactory factory)
    {
        _client = factory.CreateClient();
    }

    [Fact]
    public async Task RegisterPackage_WithValidData_ReturnsCreated()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            OriginWarehouse = "Hamburg Distribution Hub",
            FinalDestination = "Berlin Logistics Center",
            ShipmentReference = "SHIP-TEST-001"
        };

        // Act
        var response = await _client.PostAsJsonAsync("/api/packages", createDto);

        // Assert
        Assert.Equal(HttpStatusCode.Created, response.StatusCode);

        var package = await response.Content.ReadFromJsonAsync<PackageResponseDto>();
        Assert.NotNull(package);
        Assert.NotNull(package.TrackingNumber);
        Assert.Matches(@"^PKG-\d{5}$", package.TrackingNumber);
        Assert.Equal("Hamburg Distribution Hub", package.OriginWarehouse);
        Assert.Equal("Berlin Logistics Center", package.FinalDestination);
        Assert.Equal("Created", package.CurrentStatus);
        Assert.Equal("SHIP-TEST-001", package.ShipmentReference);
    }

    [Fact]
    public async Task RegisterPackage_WithCustomTrackingNumber_UsesProvidedNumber()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            TrackingNumber = "PKG-99999",
            OriginWarehouse = "Munich Hub",
            FinalDestination = "Frankfurt Hub"
        };

        // Act
        var response = await _client.PostAsJsonAsync("/api/packages", createDto);

        // Assert
        Assert.Equal(HttpStatusCode.Created, response.StatusCode);

        var package = await response.Content.ReadFromJsonAsync<PackageResponseDto>();
        Assert.NotNull(package);
        Assert.Equal("PKG-99999", package.TrackingNumber);
    }

    [Fact]
    public async Task RegisterPackage_WithInvalidTrackingNumberFormat_ReturnsBadRequest()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            TrackingNumber = "INVALID123",
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Hub"
        };

        // Act
        var response = await _client.PostAsJsonAsync("/api/packages", createDto);

        // Assert
        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);

        var content = await response.Content.ReadAsStringAsync();
        // The validation error may come from model validation or service
        Assert.False(string.IsNullOrEmpty(content), "Response should contain error details");
    }

    [Fact]
    public async Task RegisterPackage_WithDuplicateTrackingNumber_ReturnsConflict()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            TrackingNumber = "PKG-88888",
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Hub"
        };

        // Create first package
        var firstResponse = await _client.PostAsJsonAsync("/api/packages", createDto);
        Assert.Equal(HttpStatusCode.Created, firstResponse.StatusCode);

        // Act - Attempt to create duplicate
        var secondResponse = await _client.PostAsJsonAsync("/api/packages", createDto);

        // Assert
        Assert.Equal(HttpStatusCode.Conflict, secondResponse.StatusCode);

        var error = await secondResponse.Content.ReadFromJsonAsync<ErrorResponseDto>();
        Assert.NotNull(error);
        Assert.Contains("unique", error.Error, StringComparison.OrdinalIgnoreCase);
    }

    [Fact]
    public async Task RegisterPackage_WithoutOriginWarehouse_ReturnsBadRequest()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            OriginWarehouse = "", // Required field missing
            FinalDestination = "Berlin Hub"
        };

        // Act
        var response = await _client.PostAsJsonAsync("/api/packages", createDto);

        // Assert
        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    [Fact]
    public async Task RegisterPackage_WithoutFinalDestination_ReturnsBadRequest()
    {
        // Arrange
        var createDto = new CreatePackageDto
        {
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "" // Required field missing
        };

        // Act
        var response = await _client.PostAsJsonAsync("/api/packages", createDto);

        // Assert
        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    [Fact]
    public async Task TrackPackage_WithExistingTrackingNumber_ReturnsPackage()
    {
        // Arrange - Create a package first
        var createDto = new CreatePackageDto
        {
            TrackingNumber = "PKG-77777",
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Hub"
        };

        var createResponse = await _client.PostAsJsonAsync("/api/packages", createDto);
        Assert.Equal(HttpStatusCode.Created, createResponse.StatusCode);

        // Act - Track the package
        var trackResponse = await _client.GetAsync("/api/packages/track/PKG-77777");

        // Assert
        Assert.Equal(HttpStatusCode.OK, trackResponse.StatusCode);

        var package = await trackResponse.Content.ReadFromJsonAsync<PackageResponseDto>();
        Assert.NotNull(package);
        Assert.Equal("PKG-77777", package.TrackingNumber);
    }

    [Fact]
    public async Task TrackPackage_WithNonExistingTrackingNumber_ReturnsNotFound()
    {
        // Act
        var response = await _client.GetAsync("/api/packages/track/PKG-00000");

        // Assert
        Assert.Equal(HttpStatusCode.NotFound, response.StatusCode);

        var error = await response.Content.ReadFromJsonAsync<ErrorResponseDto>();
        Assert.NotNull(error);
        Assert.Contains("Package not found", error.Error);
    }

    [Fact]
    public async Task GetAllPackages_ReturnsPackageList()
    {
        // Arrange - Create some packages
        var createDto1 = new CreatePackageDto
        {
            OriginWarehouse = "Hamburg Hub",
            FinalDestination = "Berlin Hub"
        };

        var createDto2 = new CreatePackageDto
        {
            OriginWarehouse = "Munich Hub",
            FinalDestination = "Frankfurt Hub"
        };

        await _client.PostAsJsonAsync("/api/packages", createDto1);
        await _client.PostAsJsonAsync("/api/packages", createDto2);

        // Act
        var response = await _client.GetAsync("/api/packages");

        // Assert
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);

        var packages = await response.Content.ReadFromJsonAsync<IEnumerable<PackageResponseDto>>();
        Assert.NotNull(packages);
        Assert.True(packages.Count() >= 2);
    }

    [Fact]
    public async Task GetAllPackages_WithPagination_ReturnsLimitedResults()
    {
        // Arrange - Create multiple packages
        for (int i = 0; i < 5; i++)
        {
            var createDto = new CreatePackageDto
            {
                OriginWarehouse = $"Hub {i}",
                FinalDestination = $"Destination {i}"
            };
            await _client.PostAsJsonAsync("/api/packages", createDto);
        }

        // Act
        var response = await _client.GetAsync("/api/packages?skip=0&take=3");

        // Assert
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);

        var packages = await response.Content.ReadFromJsonAsync<IEnumerable<PackageResponseDto>>();
        Assert.NotNull(packages);
        Assert.True(packages.Count() <= 3);
    }
}
