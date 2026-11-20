using System.Net;
using FluentAssertions;
using Xunit;

namespace AiToolkitNetApi.Tests.Integration;

/// <summary>
/// Integration tests for StatusController
/// </summary>
public class StatusControllerTests : IClassFixture<CustomWebApplicationFactory>
{
    private readonly HttpClient _client;

    public StatusControllerTests(CustomWebApplicationFactory factory)
    {
        _client = factory.CreateClient();
    }

    [Fact]
    public async Task Get_ReturnsSuccessStatusCode()
    {
        // Act
        var response = await _client.GetAsync("/api/status");

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.OK);
    }

    [Fact]
    public async Task Get_ReturnsStatusObject()
    {
        // Act
        var response = await _client.GetAsync("/api/status");
        var content = await response.Content.ReadAsStringAsync();

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.OK);
        content.Should().Contain("Running");
        content.Should().ContainAny("Timestamp", "timestamp"); // Case insensitive check
    }

    [Fact]
    public async Task Ping_ReturnsSuccessStatusCode()
    {
        // Act
        var response = await _client.GetAsync("/api/status/ping");

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.OK);
    }

    [Fact]
    public async Task Ping_ReturnsPongMessage()
    {
        // Act
        var response = await _client.GetAsync("/api/status/ping");
        var content = await response.Content.ReadAsStringAsync();

        // Assert
        response.StatusCode.Should().Be(HttpStatusCode.OK);
        content.Should().Contain("pong");
    }
}
