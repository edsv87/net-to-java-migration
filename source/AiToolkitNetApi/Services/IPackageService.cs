using AiToolkitNetApi.Models;
using AiToolkitNetApi.Models.DTOs;

namespace AiToolkitNetApi.Services;

/// <summary>
/// Service interface for package management operations
/// </summary>
public interface IPackageService
{
    /// <summary>
    /// Register a new package in the system
    /// </summary>
    Task<PackageResponseDto> RegisterPackageAsync(CreatePackageDto createDto, string? createdBy = null);

    /// <summary>
    /// Get package by tracking number
    /// </summary>
    Task<PackageResponseDto?> GetPackageByTrackingNumberAsync(string trackingNumber);

    /// <summary>
    /// Get package by ID
    /// </summary>
    Task<PackageResponseDto?> GetPackageByIdAsync(int id);

    /// <summary>
    /// Get all packages with pagination
    /// </summary>
    Task<IEnumerable<PackageResponseDto>> GetAllPackagesAsync(int skip = 0, int take = 50);
}
