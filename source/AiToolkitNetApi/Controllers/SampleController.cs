using AiToolkitNetApi.Data;
using AiToolkitNetApi.Models;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace AiToolkitNetApi.Controllers;

/// <summary>
/// Sample CRUD controller demonstrating authentication
/// </summary>
[ApiController]
[Route("api/[controller]")]
public class SampleController : ControllerBase
{
    private readonly ApplicationDbContext _context;
    private readonly ILogger<SampleController> _logger;

    public SampleController(ApplicationDbContext context, ILogger<SampleController> logger)
    {
        _context = context;
        _logger = logger;
    }

    /// <summary>
    /// Get all sample entities (public endpoint)
    /// </summary>
    [HttpGet]
    [AllowAnonymous]
    public async Task<ActionResult<IEnumerable<SampleEntity>>> GetAll()
    {
        return await _context.SampleEntities.ToListAsync();
    }

    /// <summary>
    /// Get a specific sample entity by ID (requires authentication)
    /// </summary>
    [HttpGet("{id}")]
    [Authorize]
    public async Task<ActionResult<SampleEntity>> GetById(int id)
    {
        var entity = await _context.SampleEntities.FindAsync(id);
        
        if (entity == null)
        {
            return NotFound();
        }

        return entity;
    }

    /// <summary>
    /// Create a new sample entity (requires authentication)
    /// </summary>
    [HttpPost]
    [Authorize]
    public async Task<ActionResult<SampleEntity>> Create(SampleEntity entity)
    {
        _context.SampleEntities.Add(entity);
        await _context.SaveChangesAsync();

        return CreatedAtAction(nameof(GetById), new { id = entity.Id }, entity);
    }

    /// <summary>
    /// Update an existing sample entity (requires authentication)
    /// </summary>
    [HttpPut("{id}")]
    [Authorize]
    public async Task<IActionResult> Update(int id, SampleEntity entity)
    {
        if (id != entity.Id)
        {
            return BadRequest();
        }

        _context.Entry(entity).State = EntityState.Modified;

        try
        {
            await _context.SaveChangesAsync();
        }
        catch (DbUpdateConcurrencyException)
        {
            if (!await _context.SampleEntities.AnyAsync(e => e.Id == id))
            {
                return NotFound();
            }
            throw;
        }

        return NoContent();
    }

    /// <summary>
    /// Delete a sample entity (requires authentication)
    /// </summary>
    [HttpDelete("{id}")]
    [Authorize]
    public async Task<IActionResult> Delete(int id)
    {
        var entity = await _context.SampleEntities.FindAsync(id);
        if (entity == null)
        {
            return NotFound();
        }

        _context.SampleEntities.Remove(entity);
        await _context.SaveChangesAsync();

        return NoContent();
    }
}
