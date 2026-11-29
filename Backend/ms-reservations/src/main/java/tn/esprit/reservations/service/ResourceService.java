package tn.esprit.reservations.service;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import tn.esprit.reservations.dto.ResourceRequest;
import tn.esprit.reservations.dto.ResourceResponse;
import tn.esprit.reservations.entity.Resource;
import tn.esprit.reservations.entity.ResourceType;

import tn.esprit.reservations.exception.BadRequestException;
import tn.esprit.reservations.exception.ConflictException;
import tn.esprit.reservations.exception.NotFoundException;
import tn.esprit.reservations.repository.ResourceRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ResourceService {
    private final ResourceRepository repo;
    public ResourceService(ResourceRepository repo) { this.repo = repo; }

    @Transactional
    public ResourceResponse create(ResourceRequest req) {
        checkKind(req);
        String name = req.name().trim();
        if (repo.existsByNameIgnoreCaseAndType(name, req.type()))
            throw new ConflictException("Une ressource « " + name + " » de type " + req.type() + " existe déjà");
        Resource r = new Resource();
        apply(r, req);
        return ResourceResponse.from(repo.save(r));
    }

    @Transactional
    public ResourceResponse update(Long id, ResourceRequest req) {
        checkKind(req);
        Resource r = find(id);
        String name = req.name().trim();
        if (repo.existsByNameIgnoreCaseAndTypeAndIdNot(name, req.type(), id))
            throw new ConflictException("Une ressource « " + name + " » de type " + req.type() + " existe déjà");
        apply(r, req);
        return ResourceResponse.from(r);
    }

    @Transactional
    public void deactivate(Long id) {
        Resource resource = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Ressource " + id + " introuvable"));
        resource.setActive(false);
        repo.save(resource);
    }

    @Transactional
    public ResourceResponse setActive(Long id, boolean active) {
        Resource r = find(id);
        r.setActive(active);
        return ResourceResponse.from(r);
    }

    public ResourceResponse get(Long id) { return ResourceResponse.from(find(id)); }

    public List<ResourceResponse> list(ResourceType type, Boolean active) {
        List<Resource> found =
                type != null && active != null ? repo.findByTypeAndActiveOrderByName(type, active)
                        : type != null ? repo.findByTypeOrderByName(type)
                        : active != null ? repo.findByActiveOrderByName(active)
                        : repo.findAll(Sort.by("name"));
        return found.stream().map(ResourceResponse::from).toList();
    }

    private Resource find(Long id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Ressource " + id + " introuvable"));
    }

    private void checkKind(ResourceRequest req) {
        if (req.type() == ResourceType.ROOM) {
            if (req.capacity() == null) throw new BadRequestException("Une salle exige une capacité");
            if (req.totalQuantity() != null) throw new BadRequestException("Une salle n'a pas de quantité totale");
        } else {
            if (req.totalQuantity() == null) throw new BadRequestException("Un matériel exige une quantité totale");
            if (req.capacity() != null) throw new BadRequestException("Un matériel n'a pas de capacité");
        }
    }

    private void apply(Resource r, ResourceRequest req) {
        r.setName(req.name().trim());
        r.setType(req.type());
        r.setCapacity(req.capacity());
        r.setTotalQuantity(req.totalQuantity());
    }
}