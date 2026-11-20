using AiToolkitNetApi.Models.DTOs;
using AiToolkitNetApi.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace AiToolkitNetApi.Controllers;

/// <summary>
/// Controller for package management operations
/// </summary>
[ApiController]
[Route("api/[controller]")]
public class PackagesController : ControllerBase
{
    private readonly IPackageService _packageService;
    private readonly ILogger<PackagesController> _logger;

    public PackagesController(IPackageService packageService, ILogger<PackagesController> logger)
    {
        _packageService = packageService;
        _logger = logger;
    }

    /// <summary>
    /// Register a new package (requires authentication)
    /// </summary>
    /// <param name="createDto">Package creation details</param>
    /// <returns>Created package details</returns>
    [HttpPost]
    [Authorize]
    [ProducesResponseType(typeof(PackageResponseDto), StatusCodes.Status201Created)]
    [ProducesResponseType(typeof(ErrorResponseDto), StatusCodes.Status400BadRequest)]
    [ProducesResponseType(typeof(ErrorResponseDto), StatusCodes.Status409Conflict)]
    public async Task<IActionResult> RegisterPackage([FromBody] CreatePackageDto createDto)
    {
        try
        {
            // Get username from claims (if available)
            var username = User?.Identity?.Name ?? "System";

            var package = await _packageService.RegisterPackageAsync(createDto, username);

            _logger.LogInformation("Package {TrackingNumber} registered successfully by {User}", 
                package.TrackingNumber, username);

            return CreatedAtAction(
                nameof(GetPackageByTrackingNumber), 
                new { trackingNumber = package.TrackingNumber }, 
                package);
        }
        catch (ArgumentException ex)
        {
            _logger.LogWarning(ex, "Invalid package registration request");
            return BadRequest(new ErrorResponseDto 
            { 
                Error = "Invalid tracking number format",
                Details = ex.Message 
            });
        }
        catch (InvalidOperationException ex) when (ex.Message.Contains("unique"))
        {
            _logger.LogWarning(ex, "Duplicate tracking number attempt");
            return Conflict(new ErrorResponseDto 
            { 
                Error = "Tracking number must be unique",
                Details = ex.Message 
            });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error registering package");
            return StatusCode(StatusCodes.Status500InternalServerError, 
                new ErrorResponseDto { Error = "An error occurred while registering the package" });
        }
    }

    /// <summary>
    /// Get package by tracking number (public endpoint)
    /// </summary>
    /// <param name="trackingNumber">Tracking number to search for</param>
    /// <returns>Package details if found</returns>
    [HttpGet("track/{trackingNumber}")]
    [ProducesResponseType(typeof(PackageResponseDto), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ErrorResponseDto), StatusCodes.Status404NotFound)]
    public async Task<IActionResult> GetPackageByTrackingNumber(string trackingNumber)
    {
        try
        {
            var package = await _packageService.GetPackageByTrackingNumberAsync(trackingNumber);

            if (package == null)
            {
                return NotFound(new ErrorResponseDto 
                { 
                    Error = "Package not found",
                    Details = $"No package found with tracking number: {trackingNumber}"
                });
            }

            return Ok(package);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error retrieving package {TrackingNumber}", trackingNumber);
            return StatusCode(StatusCodes.Status500InternalServerError, 
                new ErrorResponseDto { Error = "An error occurred while retrieving the package" });
        }
    }

    /// <summary>
    /// Get package by ID (requires authentication)
    /// </summary>
    /// <param name="id">Package ID</param>
    /// <returns>Package details if found</returns>
    [HttpGet("{id:int}")]
    [Authorize]
    [ProducesResponseType(typeof(PackageResponseDto), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ErrorResponseDto), StatusCodes.Status404NotFound)]
    public async Task<IActionResult> GetPackageById(int id)
    {
        try
        {
            var package = await _packageService.GetPackageByIdAsync(id);

            if (package == null)
            {
                return NotFound(new ErrorResponseDto 
                { 
                    Error = "Package not found",
                    Details = $"No package found with ID: {id}"
                });
            }

            return Ok(package);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error retrieving package {PackageId}", id);
            return StatusCode(StatusCodes.Status500InternalServerError, 
                new ErrorResponseDto { Error = "An error occurred while retrieving the package" });
        }
    }

    /// <summary>
    /// Get all packages with pagination (requires authentication)
    /// </summary>
    /// <param name="skip">Number of records to skip</param>
    /// <param name="take">Number of records to take (max 100)</param>
    /// <returns>List of packages</returns>
    [HttpGet]
    [Authorize]
    [ProducesResponseType(typeof(IEnumerable<PackageResponseDto>), StatusCodes.Status200OK)]
    public async Task<IActionResult> GetAllPackages([FromQuery] int skip = 0, [FromQuery] int take = 50)
    {
        try
        {
            // Limit max take to prevent abuse
            take = Math.Min(take, 100);

            var packages = await _packageService.GetAllPackagesAsync(skip, take);
            return Ok(packages);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error retrieving packages");
            return StatusCode(StatusCodes.Status500InternalServerError, 
                new ErrorResponseDto { Error = "An error occurred while retrieving packages" });
        }
    }
}
