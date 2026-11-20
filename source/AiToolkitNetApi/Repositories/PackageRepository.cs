using AiToolkitNetApi.Data;
using AiToolkitNetApi.Models;
using Microsoft.EntityFrameworkCore;

namespace AiToolkitNetApi.Repositories;

/// <summary>
/// Repository implementation for Package operations
/// </summary>
public class PackageRepository : IPackageRepository
{
    private readonly ApplicationDbContext _context;

    public PackageRepository(ApplicationDbContext context)
    {
        _context = context;
    }

    public async Task<Package?> GetByTrackingNumberAsync(string trackingNumber)
    {
        return await _context.Packages
            .FirstOrDefaultAsync(p => p.TrackingNumber == trackingNumber);
    }

    public async Task<Package?> GetByIdAsync(int id)
    {
        return await _context.Packages.FindAsync(id);
    }

    public async Task<bool> TrackingNumberExistsAsync(string trackingNumber)
    {
        return await _context.Packages
            .AnyAsync(p => p.TrackingNumber == trackingNumber);
    }

    public async Task<Package> CreateAsync(Package package)
    {
        _context.Packages.Add(package);
        await _context.SaveChangesAsync();
        return package;
    }

    public async Task<Package> UpdateAsync(Package package)
    {
        _context.Packages.Update(package);
        await _context.SaveChangesAsync();
        return package;
    }

    public async Task<IEnumerable<Package>> GetAllAsync(int skip = 0, int take = 50)
    {
        return await _context.Packages
            .OrderByDescending(p => p.CreatedAt)
            .Skip(skip)
            .Take(take)
            .ToListAsync();
    }
}
