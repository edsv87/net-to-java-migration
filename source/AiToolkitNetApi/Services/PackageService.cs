using AiToolkitNetApi.Models;
using AiToolkitNetApi.Models.DTOs;
using AiToolkitNetApi.Repositories;
using System.Text.RegularExpressions;

namespace AiToolkitNetApi.Services;

/// <summary>
/// Service implementation for package management operations
/// </summary>
public class PackageService : IPackageService
{
    private readonly IPackageRepository _packageRepository;
    private static readonly Random _random = new();
    private static readonly Regex TrackingNumberPattern = new(@"^PKG-\d{5}$", RegexOptions.Compiled);

    public PackageService(IPackageRepository packageRepository)
    {
        _packageRepository = packageRepository;
    }

    public async Task<PackageResponseDto> RegisterPackageAsync(CreatePackageDto createDto, string? createdBy = null)
    {
        // Generate or validate tracking number
        string trackingNumber;
        
        if (!string.IsNullOrEmpty(createDto.TrackingNumber))
        {
            // Validate provided tracking number format
            if (!TrackingNumberPattern.IsMatch(createDto.TrackingNumber))
            {
                throw new ArgumentException("Invalid tracking number format. Expected format: PKG-XXXXX");
            }

            trackingNumber = createDto.TrackingNumber;
        }
        else
        {
            // Generate unique tracking number
            trackingNumber = await GenerateUniqueTrackingNumberAsync();
        }

        // Check if tracking number already exists
        if (await _packageRepository.TrackingNumberExistsAsync(trackingNumber))
        {
            throw new InvalidOperationException("Tracking number must be unique");
        }

        // Create package entity
        var package = new Package
        {
            TrackingNumber = trackingNumber,
            ShipmentReference = createDto.ShipmentReference,
            OriginWarehouse = createDto.OriginWarehouse,
            FinalDestination = createDto.FinalDestination,
            CurrentStatus = "Created",
            CreatedAt = DateTime.UtcNow,
            CreatedBy = createdBy ?? "System"
        };

        // Save to repository
        var createdPackage = await _packageRepository.CreateAsync(package);

        // Map to response DTO
        return MapToResponseDto(createdPackage);
    }

    public async Task<PackageResponseDto?> GetPackageByTrackingNumberAsync(string trackingNumber)
    {
        var package = await _packageRepository.GetByTrackingNumberAsync(trackingNumber);
        return package != null ? MapToResponseDto(package) : null;
    }

    public async Task<PackageResponseDto?> GetPackageByIdAsync(int id)
    {
        var package = await _packageRepository.GetByIdAsync(id);
        return package != null ? MapToResponseDto(package) : null;
    }

    public async Task<IEnumerable<PackageResponseDto>> GetAllPackagesAsync(int skip = 0, int take = 50)
    {
        var packages = await _packageRepository.GetAllAsync(skip, take);
        return packages.Select(MapToResponseDto);
    }

    /// <summary>
    /// Generate a unique tracking number in format PKG-XXXXX
    /// </summary>
    private async Task<string> GenerateUniqueTrackingNumberAsync()
    {
        string trackingNumber;
        int attempts = 0;
        const int maxAttempts = 100;

        do
        {
            // Generate 5-digit random number
            int randomNumber = _random.Next(10000, 99999);
            trackingNumber = $"PKG-{randomNumber}";
            attempts++;

            if (attempts >= maxAttempts)
            {
                throw new InvalidOperationException("Unable to generate unique tracking number after maximum attempts");
            }
        }
        while (await _packageRepository.TrackingNumberExistsAsync(trackingNumber));

        return trackingNumber;
    }

    /// <summary>
    /// Map Package entity to PackageResponseDto
    /// </summary>
    private static PackageResponseDto MapToResponseDto(Package package)
    {
        return new PackageResponseDto
        {
            Id = package.Id,
            TrackingNumber = package.TrackingNumber,
            ShipmentReference = package.ShipmentReference,
            OriginWarehouse = package.OriginWarehouse,
            FinalDestination = package.FinalDestination,
            CurrentStatus = package.CurrentStatus,
            CreatedAt = package.CreatedAt
        };
    }
}
