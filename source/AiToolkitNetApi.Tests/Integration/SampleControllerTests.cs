using System.Net;
using System.Net.Http.Json;
using AiToolkitNetApi.Models;
using FluentAssertions;
using Xunit;

namespace AiToolkitNetApi.Tests.Integration;

/// <summary>
/// Integration tests for SampleController
/// </summary>
public class SampleControllerTests : IClassFixture<CustomWebApplicationFactory>
{
    private readonly HttpClient _client;

    public SampleControllerTests(CustomWebApplicationFactory factory)
    {
        _client = factory.CreateClient();
    }

    [Fact]
    public async Task GetAll_ReturnsSuccessStatusCode()
    {
        // Act
        var response = await _client.GetAsync("/api/sample");

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.OK);
    }

    [Fact]
    public async Task GetAll_ReturnsListOfEntities()
    {
        // Act
        var response = await _client.GetAsync("/api/sample");
        var entities = await response.Content.ReadFromJsonAsync<List<SampleEntity>>();

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.OK);
        entities.Should().NotBeNull();
        entities.Should().HaveCount(2);
        entities![0].Name.Should().Be("Test Entity 1");
        entities[1].Name.Should().Be("Test Entity 2");
    }

    [Fact]
    public async Task GetById_WithoutAuth_ReturnsUnauthorized()
    {
        // Act
        var response = await _client.GetAsync("/api/sample/1");

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.Unauthorized);
    }

    [Fact]
    public async Task Create_WithoutAuth_ReturnsUnauthorized()
    {
        // Arrange
        var newEntity = new SampleEntity
        {
            Name = "New Entity",
            Description = "New Description"
        };

        // Act
        var response = await _client.PostAsJsonAsync("/api/sample", newEntity);

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.Unauthorized);
    }

    [Fact]
    public async Task Update_WithoutAuth_ReturnsUnauthorized()
    {
        // Arrange
        var updateEntity = new SampleEntity
        {
            Id = 1,
            Name = "Updated Entity",
            Description = "Updated Description"
        };

        // Act
        var response = await _client.PutAsJsonAsync("/api/sample/1", updateEntity);

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.Unauthorized);
    }

    [Fact]
    public async Task Delete_WithoutAuth_ReturnsUnauthorized()
    {
        // Act
        var response = await _client.DeleteAsync("/api/sample/1");

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.Unauthorized);
    }
}
